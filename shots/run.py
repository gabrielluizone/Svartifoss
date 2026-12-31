"""Drives the real app on the emulator. Messages are handed to the app's own receiver by the device's
root shell; nothing here talks to Firebase."""
import glob, os, re, subprocess, time, traceback
PKG='com.svartifoss.snfell'
MAIN=f'{PKG}/.view.mainactivity.MainActivity'
WINDOW=f'{PKG}/.view.notifications.NotificationsActivity'
OUT='out'; os.makedirs(OUT,exist_ok=True)
log=open(f'{OUT}/run.log','w')
def say(*a):
    print(*a,flush=True); print(*a,file=log,flush=True)
def sh(cmd,timeout=90):
    try: r=subprocess.run(['adb','shell',cmd],capture_output=True,text=True,timeout=timeout)
    except subprocess.TimeoutExpired: say('TIMEOUT',cmd); return ''
    o=(r.stdout+r.stderr).strip(); say('$',cmd[:300]); 
    if o: say('  ',o[:600].replace('\n','\n   '))
    return o
def adb(*a):
    r=subprocess.run(['adb',*a],capture_output=True,text=True); say('adb',*a,(r.stdout+r.stderr).strip()[:400]); return r
def shot(name):
    d=subprocess.run(['adb','exec-out','screencap','-p'],capture_output=True).stdout
    open(f'{OUT}/{name}.png','wb').write(d); say('SHOT',name,len(d))
def dump():
    sh('rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml >/dev/null 2>&1')
    return subprocess.run(['adb','shell','cat /sdcard/u.xml'],capture_output=True,text=True).stdout
def find(pattern,x=None):
    x=x or dump()
    for m in re.finditer(r'<node [^>]*>',x):
        n=m.group(0)
        t=' '.join(re.findall(r'(?:text|content-desc)="([^"]*)"',n))
        if re.search(pattern,t):
            b=list(map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n).groups()))
            return (b[0]+b[2])//2,(b[1]+b[3])//2,t
def tap(pattern,wait=2.5):
    p=find(pattern)
    if not p: say('NOT FOUND',pattern); return False
    say('TAP',p); sh(f'input tap {p[0]} {p[1]}'); time.sleep(wait); return True
def start(c,wait=5,extra=''): sh(f'am start -W -n {c} {extra}'); time.sleep(wait)
def home(): sh('input keyevent KEYCODE_HOME'); time.sleep(1.5)
def top(): return sh("dumpsys activity activities | grep -m1 -E 'ResumedActivity'")
def push(id,title,body,url=None,image=None,ago=0,wait=4):
    q=lambda s:"'"+s.replace("'","'\\''")+"'"
    c=(f"am broadcast -f 0x10000000 -a com.google.android.c2dm.intent.RECEIVE -n {PKG}/com.google.firebase.iid.FirebaseInstanceIdReceiver "
       f"--es from 000 --es google.message_id {q(id)} --es google.sent_time {int((time.time()-ago)*1000)} --es gcm.n.e 1 --es gcm.n.title {q(title)} --es gcm.n.body {q(body)}")
    if url: c+=f" --es url {q(url)}"
    if image: c+=f" --es gcm.n.image {q(image)}"
    sh(c); time.sleep(wait)
def history(label):
    say('HISTORY',label); return sh(f'cat /data/data/{PKG}/shared_prefs/announcement_history.xml 2>/dev/null')
def shown(label):
    say('SHOWN',label); return sh(f"dumpsys notification --noredact | grep -E 'NotificationRecord.*{PKG}|android.title=' | head -20")
def prefs(name,body):
    d=f'/data/data/{PKG}/shared_prefs'
    open('/tmp/p.xml','w').write("<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n"+body+"\n</map>\n")
    adb('push','/tmp/p.xml','/data/local/tmp/p.xml')
    sh(f'mkdir -p {d}; cp /data/local/tmp/p.xml {d}/{name}.xml; U=$(stat -c %u /data/data/{PKG}); chown -R $U:$U {d}; restorecon -R {d}')
def step(f):
    say('\n=====',f.__name__)
    try: f()
    except Exception: say(traceback.format_exc())

def setup():
    adb('root'); time.sleep(4); adb('wait-for-device')
    sh('settings put global hide_error_dialogs 1; settings put global anr_show_background 0; settings put system screen_off_timeout 1800000')
    time.sleep(20)
    for a in glob.glob('mobile/build/outputs/apk/github/debug/*.apk')+glob.glob('mobile/build/outputs/apk/androidTest/github/debug/*.apk'): adb('install','-r','-g',a)
    prefs('quick_start','<boolean name="seen" value="true" />')
    prefs(f'{PKG}_preferences','<boolean name="notification_access_prompted" value="true" />')
    home()

def access_missing():
    start(MAIN,10); shot('01_main_access_missing')
    tap('^Notifications'); say(top()); shot('02_window_access_missing')
    tap('^Open Settings$',4); say(top()); shot('03_system_settings')

def closed_app_push():
    home(); sh(f'am kill {PKG}'); time.sleep(2)
    say('PID before', sh(f'pidof {PKG}') or 'none: the app is closed')
    push('0:1001%local','Svartifoss 5 is here','A big update, with 21 new layouts for your watch and much more.',ago=3600*26)
    say('PID after', sh(f'pidof {PKG}')); shown('closed'); history('closed')
    push('0:1001%local','Svartifoss 5 is here','A big update, with 21 new layouts for your watch and much more.'); history('same message again')

def tap_the_notification():
    sh('cmd statusbar expand-notifications'); time.sleep(3); shot('04_shade')
    if not tap('Svartifoss 5 is here',8): sh('cmd statusbar collapse')
    say(top()); shot('05_opened_from_shade'); shown('after opening')
    sh('input keyevent KEYCODE_BACK'); time.sleep(3); say(top()); shot('06_back_from_shade')

def granted():
    sh(f'cmd notification allow_listener {PKG}/{PKG}.NotificationService'); time.sleep(2)
    home(); start(MAIN,4); shot('07_main_plain_bell')

def foreground_push():
    push('0:1002%local','New community themes','Ten themes made by other people were added to the store this week.',wait=1.5); shot('08_main_notice')
    time.sleep(6); shot('09_main_unread'); shown('foreground'); history('foreground')

def pt_br():
    sh(f'cmd locale set-app-locales {PKG} --user 0 --locales pt-BR'); time.sleep(4)
    home(); sh(f'am kill {PKG}'); time.sleep(1)
    push('0:1003%local','Um recado com imagem e link','Toque no botão para abrir a página. O texto pode ter mais de uma linha e continua alinhado com o título do cartão.',
         url='https://github.com/gabrielluizone/Svartifoss/releases', image='https://raw.githubusercontent.com/gabrielluizone/Svartifoss/master/docs/images/Svartifoss-4-Poster.jpg',wait=8)
    start(MAIN,7); shot('10_pt_main_unread')
    tap('^Notificações',7); shot('11_pt_window_history')
    sh('input swipe 500 1800 500 700 400'); time.sleep(2); shot('12_pt_window_scrolled')
    sh('input keyevent KEYCODE_BACK'); time.sleep(3); shot('13_pt_main_read')

def narrow():
    sh('wm density 480'); time.sleep(5); start(MAIN,6)
    tap('^Configurações$',4); shot('14_pt_360dp_settings'); tap('^Controles$',3); shot('15_pt_360dp_controls'); sh('wm density reset'); time.sleep(4)

def dark():
    sh('cmd uimode night yes'); time.sleep(3); start(MAIN,5); 
    sh(f'cmd notification disallow_listener {PKG}/{PKG}.NotificationService'); time.sleep(1); home(); start(MAIN,4); shot('16_pt_dark_access_missing')
    tap('^Notificações',4); shot('17_pt_dark_window')
    sh(f'cmd notification allow_listener {PKG}/{PKG}.NotificationService')

def empty_and_off():
    sh(f'am force-stop {PKG}; rm -f /data/data/{PKG}/shared_prefs/announcement_history.xml'); start(MAIN,6); tap('^Notificações',4); shot('18_pt_dark_empty')
    sh('cmd uimode night no'); time.sleep(4); shot('19_pt_empty')
    sh(f'am force-stop {PKG}'); f=f'/data/data/{PKG}/shared_prefs/{PKG}_preferences.xml'
    sh(f"grep -c announcements {f}; sed -i '/announcements_enabled/d' {f}; sed -i 's#</map>#<boolean name=\"announcements_enabled\" value=\"false\" /></map>#' {f}; tail -c 200 {f}")
    start(MAIN,6); sh('cmd notification list'); home()
    push('0:1004%local','Must not be kept','Announcements are off.'); history('switched off'); shown('switched off')
    start(WINDOW,4); shot('20_pt_off'); tap('^Ativar$',3); shot('21_pt_turned_on')

def in_app():
    sh('cmd statusbar collapse'); home()
    say(sh(f'am instrument -w -e class com.svartifoss.snfell.shots.InAppMessagesTest {PKG}.test/androidx.test.runner.AndroidJUnitRunner',240))
    adb('pull','/data/local/tmp/svtfs-inapp',OUT); history('after in-app')

for f in [setup,access_missing,closed_app_push,tap_the_notification,granted,foreground_push,pt_br,narrow,dark,empty_and_off,in_app]: step(f)
open(f'{OUT}/logcat.txt','w').write(subprocess.run(['adb','logcat','-d','-v','time'],capture_output=True,text=True,errors='replace').stdout[-1500000:])
