#!/bin/bash
# Records which code the phone app runs while it starts and its tabs open, for
# mobile/src/main/baseline-prof.txt.
#
#   tools/baseline-profile/record-phone.sh <adb serial> <output file>
#
# Needs the debug build, no root. It switches tabs and scrolls: no setting changes.
set -u
serial=$1; out=$2; app=com.svartifoss.snfell
adb=$(command -v adb || echo "$HOME/android-sdk/platform-tools/adb")
on() { timeout 60 "$adb" -s "$serial" shell "$@"; }

launcher=$(on "cmd package resolve-activity --brief -c android.intent.category.LAUNCHER $app" | tail -1 | tr -d '\r')
read -r width height < <(on wm size | tail -1 | tr -d '\r' | sed -E 's/.* ([0-9]+)x([0-9]+)/\1 \2/')
# Android records into a file that it does not create for every app. The app does, some seconds
# after the first start of a new version, and only the next process is recorded.
on "input keyevent KEYCODE_WAKEUP
    for start in 1 2; do am force-stop $app; sleep 1; am start -W -n $launcher; sleep 8; done" > /dev/null
on "for tab in 3 5 7 1; do
        # Checked before each tap, since somebody may have picked up the phone.
        dumpsys activity activities 2>/dev/null | grep mResumedActivity | grep -q $app || { echo 'the app is not in front'; exit; }
        input tap \$(($width * tab / 8)) \$(($height * 963 / 1000)); sleep 2.5
        for from in 7 7 3; do
            input swipe $((width / 2)) \$(($height * from / 10)) $((width / 2)) \$(($height * (10 - from) / 10)) 250; sleep 1
        done
    done
    # SIGUSR1 makes ART write the profile now instead of at its next chance.
    run-as $app kill -10 \$(pidof $app); sleep 3
    cmd package dump-profiles $app"
on "cat /data/misc/profman/$app-primary.prof.txt" > "$out"
wc -l "$out"
