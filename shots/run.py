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
def bell(wait=4): sh('input tap 889 200'); time.sleep(wait); say(top())
def close(): home(); sh(f'kill -9 $(pidof {PKG})'); time.sleep(1.5); say('PID now', sh(f'pidof {PKG}') or 'none: the app is closed')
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
    sh(f'cmd locale set-app-locales {PKG} --user 0 --locales pt-BR'); time.sleep(1)
    start(MAIN,14); shot('01_main_access_missing'); bell(); shot('02_window_access_missing')
    tap('^Abrir configurações|^Abrir Configurações',4); say(top()); shot('03_system_settings'); sh('input keyevent KEYCODE_BACK'); time.sleep(2)
    tap('^Check your setup|^Verificar|onfira',4); say(top()); shot('03b_setup')
def closed_app_push():
    home(); close()
    push('0:1001%local','Svartifoss 5 chegou','Uma grande atualização, com 21 layouts novos para o seu relógio e muito mais.',ago=3600*26)
    say('PID after', sh(f'pidof {PKG}')); shown('closed'); history('closed')
    close()
    push('0:1003%local','Um recado com imagem e link','Toque no botão para abrir a página. O texto pode ter mais de uma linha e continua alinhado com o título do cartão.',
         url='https://github.com/gabrielluizone/Svartifoss/releases', image='https://raw.githubusercontent.com/gabrielluizone/Svartifoss/master/docs/images/Svartifoss-4-Poster.jpg',wait=8)
    history('second, closed too')
    sh(f'cmd notification allow_listener {PKG}/{PKG}.NotificationService'); time.sleep(2)
    start(MAIN,12); shot('04_main_unread'); bell(8); shot('05_window_history')
    sh('input keyevent KEYCODE_BACK'); time.sleep(3); shot('06_main_read'); bell(6); shot('07_window_read')
def link_from_shade():
    close()
    push('0:1005%local','Aviso com link','Um toque abre a página.',url='https://github.com/gabrielluizone/Svartifoss/releases')
    sh('cmd statusbar expand-notifications'); time.sleep(3); shot('08_shade')
    tap('^Aviso com link',9); say(top()); shot('09_link_opened')
def narrow():
    sh('wm density 480'); time.sleep(3); sh(f'am force-stop {PKG}'); start(MAIN,9); shot('10_360dp_watch')
    sh('input tap 945 2290'); time.sleep(4); shot('11_360dp_settings'); sh('input tap 405 2290'); time.sleep(3); shot('12_360dp_controls')
    sh('input tap 945 2290'); time.sleep(3); sh('input tap 135 2290'); time.sleep(3); shot('13_360dp_watch_again'); sh('wm density reset'); time.sleep(3)
def dark():
    sh('cmd uimode night yes'); time.sleep(2); sh(f'am force-stop {PKG}'); start(MAIN,9); bell(6); shot('14_dark_window')
    sh(f'am force-stop {PKG}; rm -f /data/data/{PKG}/shared_prefs/announcement_history.xml'); start(MAIN,9); bell(4); shot('15_dark_empty')
    sh('cmd uimode night no'); time.sleep(4); shot('16_empty')

def seed():
    sh(f'cmd locale set-app-locales {PKG} --user 0 --locales pt-BR'); time.sleep(1); start(MAIN,12); sh(f'cmd notification allow_listener {PKG}/{PKG}.NotificationService'); home(); close()
    push('0:1001%local','Svartifoss 5 chegou','Uma grande atualização, com 21 layouts novos para o seu relógio e muito mais.',ago=3600*26)
    push('0:1003%local','Temas novos na loja','Dez temas feitos por outras pessoas entraram na loja esta semana.',url='https://github.com/gabrielluizone/Svartifoss/releases', image='https://raw.githubusercontent.com/gabrielluizone/Svartifoss/master/docs/images/Svartifoss-4-Poster.jpg',wait=8)
    start(MAIN,12); shot('04_main_unread'); bell(8); shot('05_window_history')
def dark_missing():
    sh(f'cmd notification disallow_listener {PKG}/{PKG}.NotificationService'); sh('cmd uimode night yes'); time.sleep(2); sh(f'am force-stop {PKG}'); start(MAIN,10); shot('17_dark_main_missing'); bell(6); shot('18_dark_window_missing')
def titles():
    sh(f'cmd locale set-app-locales {PKG} --user 0 --locales pt-BR'); sh('wm density 480'); time.sleep(3); start(MAIN,14)
    for n,x in (('watch',135),('settings',945),('actions',675),('controls',405),('watch_again',135)):
        sh(f'input tap {x} 2215'); time.sleep(4); shot('20_360dp_'+n)
    sh('wm density 540'); time.sleep(3); start(MAIN,8); shot('21_320dp_watch'); sh('input tap 945 2200'); time.sleep(4); shot('21_320dp_settings')
for f in [setup,titles]: step(f)
open(f'{OUT}/logcat.txt','w').write(subprocess.run(['adb','logcat','-d','-v','time'],capture_output=True,text=True,errors='replace').stdout[-1500000:])
