"""Records the first open of the phone app on an emulator: python3 record.py <out> <case...>."""
import re, subprocess, sys, time, pathlib

PKG = "com.svartifoss.snfell"
OUT = pathlib.Path(sys.argv[1]); OUT.mkdir(parents=True, exist_ok=True)
API = int(subprocess.run(["adb", "shell", "getprop", "ro.build.version.sdk"], capture_output=True, text=True).stdout)

def sh(cmd, timeout=90):
    try:
        return subprocess.run(["adb", "shell", cmd], capture_output=True, text=True, timeout=timeout).stdout
    except subprocess.TimeoutExpired:
        print("timeout", cmd); return ""

def scales(animator):
    sh(f"settings put global animator_duration_scale {animator}")
    for name in ("window_animation_scale", "transition_animation_scale"):
        sh(f"settings put global {name} {1 if animator else 0}")

def size():
    m = re.findall(r"(\d+)x(\d+)", sh("wm size"))[-1]
    return int(m[0]), int(m[1])

def icon():
    w, h = size()
    sh("input keyevent KEYCODE_HOME"); time.sleep(2)
    sh(f"input swipe {w//2} {int(h*.85)} {w//2} {int(h*.15)} 250"); time.sleep(3)
    last = None
    for _ in range(14):
        sh("rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml")
        dump = sh("cat /sdcard/u.xml")
        m = re.search(r'text="Svartifoss"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', dump)
        if m:
            a, b, c, d = map(int, m.groups())
            at = (a + c) // 2, (b + d) // 2
            # The launcher is still adding icons after a boot: wait until this one stays.
            if d < h - 20 and at == last: return at
            last = at; time.sleep(2); continue
        sh(f"input swipe {w//2} {int(h*.75)} {w//2} {int(h*.35)} 400"); time.sleep(1.5)
    return None

PREFS = """<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map><string name="app_theme">dark</string><string name="custom_accent_color">#E8799A</string></map>
"""

def own_look():
    """The dark theme and an accent of one's own, as somebody who chose them in Settings has them."""
    pathlib.Path("/tmp/prefs.xml").write_text(PREFS)
    subprocess.run(["adb", "push", "/tmp/prefs.xml", "/data/local/tmp/prefs.xml"]); sh("chmod 644 /data/local/tmp/prefs.xml")
    print(sh(f"run-as {PKG} sh -c 'mkdir -p shared_prefs; cat /data/local/tmp/prefs.xml > shared_prefs/{PKG}_preferences.xml; ls -l shared_prefs' 2>&1"))

def record(name, seconds, during, tap_icon=True, own=False):
    sh(f"am force-stop {PKG}"); sh(f"pm clear {PKG}"); time.sleep(1)
    at = icon() if tap_icon else None
    print(name, "icon", at)
    if at is None:
        sh("input keyevent KEYCODE_HOME"); time.sleep(2)
    if own: time.sleep(2); sh(f"am force-stop {PKG}"); own_look(); sh(f"am force-stop {PKG}")
    sh("logcat -c")
    rec = subprocess.Popen(["adb", "shell", "screenrecord", "--bit-rate", "16000000", "--time-limit", str(seconds), f"/sdcard/{name}.mp4"])
    time.sleep(1.5)
    if at: sh(f"input tap {at[0]} {at[1]}")
    else: sh(f"am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {PKG}/.view.mainactivity.MainActivity")
    during()
    try: rec.wait(seconds + 30)
    except subprocess.TimeoutExpired: rec.kill()
    time.sleep(1)
    subprocess.run(["adb", "pull", f"/sdcard/{name}.mp4", str(OUT / f"{name}.mp4")])
    sh(f"rm -f /sdcard/{name}.mp4")
    (OUT / f"{name}.png").write_bytes(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout)
    if own: print(sh(f"run-as {PKG} cat shared_prefs/{PKG}_preferences.xml | grep -e app_theme -e accent 2>&1"))
    (OUT / f"{name}.log").write_text(sh("logcat -d -v time -s AndroidRuntime:E WelcomeIntro:V ActivityTaskManager:I Choreographer:I OpenGLRenderer:I"))

def night(on): sh(f"cmd uimode night {'yes' if on else 'no'}"); time.sleep(1.5)
def nothing(): pass

# Seconds from the tap to the middle of the movement, at a twentieth of the speed.
AT = 30

CASES = {}
def case(f): CASES[f.__name__] = f; return f

@case
def light_real():
    night(False); scales(1); record("light_real", 12, nothing)
@case
def light_slow():
    night(False); scales(20); record("light_slow", 64, nothing)
@case
def dark_slow():
    night(True); scales(20); record("dark_slow", 64, nothing); night(False)
@case
def dark_real():
    night(True); scales(1); record("dark_real", 12, nothing); night(False)
@case
def narrow_large():
    w, h = size()
    sh("settings put system font_scale 1.3"); sh("wm density 300"); time.sleep(3); scales(20)
    record("narrow_large", 64, nothing, tap_icon=False)
    sh("wm density 240"); sh("settings put system font_scale 1.0"); time.sleep(3)
@case
def landscape():
    sh("wm size 1200x540"); time.sleep(5); scales(20)
    record("landscape", 64, nothing, tap_icon=False)
    sh("wm size 540x1200"); time.sleep(4)
@case
def own_slow():
    scales(20); record("own_slow", 64, nothing, tap_icon=False, own=True)
@case
def preview_own():
    """Developer, Show welcome screen, for somebody with the dark theme and an accent of their own."""
    subprocess.run(["adb", "root"]); time.sleep(6); subprocess.run(["adb", "wait-for-device"])
    sh(f"am force-stop {PKG}"); sh(f"pm clear {PKG}"); time.sleep(1); scales(1)
    sh(f"am start -n {PKG}/.view.mainactivity.MainActivity"); time.sleep(25)
    sh(f"am force-stop {PKG}"); time.sleep(1)
    at = f"shared_prefs/{PKG}_preferences.xml"
    sh(f"""run-as {PKG} sed -i -e 's|name="app_theme">[a-z]*<|name="app_theme">dark<|' -e '/custom_accent_color"/d' -e 's|</map>|<string name="custom_accent_color">#E8799A</string></map>|' {at}""")
    print(sh(f"run-as {PKG} ls -lZ {at}; run-as {PKG} grep -e app_theme -e custom_accent_color {at}"))
    sh(f"am start -n {PKG}/.view.mainactivity.MainActivity"); time.sleep(15)
    scales(20); time.sleep(1)
    rec = subprocess.Popen(["adb", "shell", "screenrecord", "--bit-rate", "16000000", "--time-limit", "64", "/sdcard/p.mp4"])
    time.sleep(2); sh(f"am start -n {PKG}/.quickstart.WelcomeActivity --ez welcome_preview true")
    rec.wait(95); time.sleep(1)
    subprocess.run(["adb", "pull", "/sdcard/p.mp4", str(OUT / "preview_own.mp4")])
@case
def tablet():
    sh("wm size 800x1280"); sh("wm density 160"); time.sleep(4); scales(20)
    record("tablet", 64, nothing, tap_icon=False)
    sh("wm size 540x1200"); sh("wm density 240"); time.sleep(3)
@case
def skip():
    w, h = size()
    def tap(): time.sleep(AT); sh(f"input tap {w//2} {h//3}")
    scales(20); record("skip", 48, tap)
@case
def press():
    def tap(): time.sleep(46); sh("input tap 390 1072")
    scales(20); record("press", 62, tap)
@case
def leave_and_return():
    def go():
        time.sleep(AT); sh("input keyevent KEYCODE_HOME"); time.sleep(3)
        sh(f"am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {PKG}/.view.mainactivity.MainActivity")
    scales(20); record("leave_and_return", 48, go)
@case
def turn():
    def go(): time.sleep(AT); sh("settings put system user_rotation 1")
    sh("settings put system accelerometer_rotation 0"); scales(20); record("turn", 48, go)
    sh("settings put system user_rotation 0"); time.sleep(3)
@case
def no_animations():
    scales(0); record("no_animations", 10, nothing); scales(1)

def reinstall():
    """As on a phone that has just installed it: nothing of the app is compiled or cached."""
    import glob
    subprocess.run(["adb", "uninstall", PKG]); subprocess.run(["adb", "install", "-t", glob.glob("apk/*.apk")[0]]); time.sleep(3)

def fresh(n):
    def run():
        reinstall(); scales(1); record(f"fresh_real_{n}", 9, nothing, tap_icon=n % 2 == 1)
    return run

def real(n, dark):
    def run():
        night(dark); scales(1); record(f"{'dark' if dark else 'light'}_real_{n}", 9, nothing); night(False)
    return run
for n in range(1, 6): CASES[f"fresh_real_{n}"] = fresh(n)
for n in range(1, 6): CASES[f"dark_real_{n}"] = real(n, True); CASES[f"light_real_{n}"] = real(n, False)

def install(which):
    subprocess.run(["adb", "uninstall", PKG]); subprocess.run(["adb", "install", "-t", f"apk/{which}.apk"]); time.sleep(3)

def sixty(which, dark, name):
    """Fifty times slower than life, so that every frame of a 60 fps video is one the app drew."""
    def run():
        install(which); night(dark); sh("wm size 720x1600"); sh("wm density 320"); time.sleep(5)
        scales(1); record("warm", 12, nothing, tap_icon=False)  # the code is compiled and cached by then
        (OUT / "warm.mp4").unlink(missing_ok=True); (OUT / "warm.png").unlink(missing_ok=True)
        scales(50); record(name, 176, nothing, tap_icon=False)
        scales(1); night(False); sh("wm size 540x1200"); sh("wm density 240"); time.sleep(3)
    return run
for which in ("before", "after"):
    CASES[f"{which}_light"] = sixty(which, False, f"{which}_light")
    CASES[f"{which}_dark"] = sixty(which, True, f"{which}_dark")

def frames(which):
    """What each frame of the introduction costs, at life's own speed."""
    def run():
        install(which); scales(1)
        for n in range(4):
            sh(f"am force-stop {PKG}"); sh(f"pm clear {PKG}"); time.sleep(1); sh("input keyevent KEYCODE_HOME"); time.sleep(2)
            sh(f"am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {PKG}/.view.mainactivity.MainActivity")
            text = ""
            for _ in range(9): time.sleep(0.5); text += sh(f"dumpsys gfxinfo {PKG} framestats")
            (OUT / f"frames_{which}_{n}.txt").write_text(text)
    return run
for which in ("before", "after"): CASES[f"frames_{which}"] = frames(which)

sh("wm size 540x1200"); sh("wm density 240"); time.sleep(5)
sh("settings put global hide_error_dialogs 1")
for name in sys.argv[2:]:
    try: CASES[name]()
    except Exception as e: print("FAILED", name, repr(e))
