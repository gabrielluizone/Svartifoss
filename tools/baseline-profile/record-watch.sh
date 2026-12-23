#!/bin/bash
# Records which code the watch app runs while its screens open, for wear/src/main/baseline-prof.txt.
#
#   tools/baseline-profile/record-watch.sh <adb serial> <output file>
#
# Needs the debug build on a watch with Android 13 or newer, no root. It only opens screens and
# scrolls lists: nothing is tapped, so no action of the wearer runs. The saved settings stay.
set -u
serial=$1; out=$2; app=com.svartifoss.snfell
adb=$(command -v adb || echo "$HOME/android-sdk/platform-tools/adb")
on() { timeout 60 "$adb" -s "$serial" shell "$@"; }

launcher=$(on "cmd package resolve-activity --brief -c android.intent.category.LAUNCHER $app" | tail -1 | tr -d '\r')
on "input keyevent KEYCODE_WAKEUP; am force-stop $app; am start -n $launcher; sleep 5" > /dev/null
for screen in queue.QueueActivity menu.MenuActivity lyrics.LyricsActivity volume.VolumeActivity \
        progress.ProgressActivity facepicker.FacePickerActivity; do
    # The front screen is checked before every gesture, since the wearer may have moved on.
    on "input keyevent KEYCODE_WAKEUP
        am broadcast -n $app/.watch.debug.OpenScreenReceiver --es screen $screen > /dev/null; sleep 2.5
        front=\$(dumpsys activity activities 2>/dev/null | grep ResumedActivity | head -1)
        case \$front in *${screen#*.}*) ;; *) echo 'not in front: $screen'; exit;; esac
        case $screen in queue*|menu*|facepicker*)
            for y in 150 150 330; do input swipe 233 \$((480 - y)) 233 \$y 200; sleep .5; done;; esac
        input keyevent 4; sleep .7"
done
# SIGUSR1 makes ART write the profile now instead of at its next chance.
on "run-as $app kill -10 \$(pidof $app); sleep 3
    cmd package dump-profiles --dump-classes-and-methods $app"
on "cat /data/misc/profman/$app-primary.prof.txt" > "$out"
wc -l "$out"
