#!/bin/bash
# Cold starts of one release APK, compiled with the profile it carries (or not at all):
#
#   tools/baseline-profile/measure-start.sh <adb serial> <apk> <profile|none> [starts]
#
# Installs over the app that is there, so the saved settings stay. Prints Android's "TotalTime" in
# milliseconds: from the request to the first frame, with the start of the process.
set -u
serial=$1; apk=$2; mode=$3; starts=${4:-10}; app=com.svartifoss.snfell
adb=$(command -v adb || echo "$HOME/android-sdk/platform-tools/adb")
on() { timeout 100 "$adb" -s "$serial" shell "$@"; }

timeout 120 "$adb" -s "$serial" install -r "$apk" | tail -1
launcher=$(on "cmd package resolve-activity --brief -c android.intent.category.LAUNCHER $app" | tail -1 | tr -d '\r')
if [ "$mode" = none ]; then
    on "cmd package compile -m verify -f $app"
else
    # result=1 means that the app has written the packed profile where Android looks for it.
    on "input keyevent KEYCODE_WAKEUP; am start -W -n $launcher > /dev/null; sleep 3
        am broadcast -a androidx.profileinstaller.action.INSTALL_PROFILE $app/androidx.profileinstaller.ProfileInstallReceiver | tail -1
        am force-stop $app; cmd package compile -m speed-profile -f $app"
fi
on "home=\$(cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -1 | cut -d/ -f1)
    dumpsys package dexopt | grep -A3 '\[$app\]' | grep -o 'status=[^]]*'
    for i in \$(seq $starts); do
        # Somebody may have picked up the phone: only the home screen and the app itself may be in front.
        dumpsys activity activities 2>/dev/null | grep ResumedActivity | grep -q -e $app -e \"\$home\" || { echo 'status: stopped, another app is in front'; break; }
        input keyevent KEYCODE_WAKEUP; am start -S -W -n $launcher | grep TotalTime; sleep 1.5
    done" | tr -d '\r' | awk '
        /status/ {print; next} /TotalTime/ {n[++c] = $2; all = all " " $2}
        END {for (i = 1; i <= c; i++) for (j = i + 1; j <= c; j++) if (n[j] < n[i]) {x = n[i]; n[i] = n[j]; n[j] = x}
             print c " starts:" all; print "median " (c % 2 ? n[(c + 1) / 2] : (n[c / 2] + n[c / 2 + 1]) / 2) " ms"}'
