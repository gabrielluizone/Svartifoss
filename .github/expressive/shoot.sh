#!/bin/bash
# Runs TwoDesignsDeviceScreenshotTest on the emulator of expressive.yml. The clock and the marks of
# the status bar are held still, so that two versions of the app can be compared dot by dot.
# Usage: shoot.sh <folder for the pictures> <designs> [palettes]
# With "all" for the designs, the other screenshot tests draw the whole app in the second one.
set -u
out=$1; designs=$2; palettes=${3:-}
tests=com.svartifoss.snfell.screenshots
if [ "$designs" = all ]; then
    arguments=(-Pandroid.testInstrumentationRunnerArguments.class="$tests.ListRowsDeviceScreenshotTest,$tests.MobileDeviceScreenshotTest"
        -Pandroid.testInstrumentationRunnerArguments.design=expressive)
else
    arguments=(-Pandroid.testInstrumentationRunnerArguments.class="$tests.TwoDesignsDeviceScreenshotTest"
        -Pandroid.testInstrumentationRunnerArguments.designs="$designs")
    [ -n "${palettes// /}" ] && arguments+=(-Pandroid.testInstrumentationRunnerArguments.palettes="$palettes")
fi
mkdir -p "$out"
adb shell settings put global hide_error_dialogs 1
adb shell settings put global anr_show_background 0
sleep 20
adb root || true
sleep 3
adb shell settings put global auto_time 0
adb shell settings put global auto_time_zone 0
adb shell setprop persist.sys.timezone UTC
adb shell "nohup sh -c 'while true; do date 010210092027.05 > /dev/null; sleep 15; done' > /dev/null 2>&1 &"
adb shell "pkill -f com.android.systemui || killall com.android.systemui" || true
sleep 15
adb shell settings put global sysui_demo_allowed 1
demo() { adb shell am broadcast -a com.android.systemui.demo "$@" > /dev/null; }
demo -e command enter
demo -e command clock -e hhmm 1009
demo -e command battery -e level 100 -e plugged false
demo -e command network -e wifi show -e level 4 -e mobile hide
demo -e command notifications -e visible false
adb shell input keyevent KEYCODE_HOME
adb shell rm -rf /data/local/tmp/svtfs-screenshots
./gradlew :mobile:connectedGithubDebugAndroidTest -Pscreenshots --stacktrace "${arguments[@]}" \
    > "$out/connected.log" 2>&1 || echo "::warning::The screenshot test reported a failure"
adb pull /data/local/tmp/svtfs-screenshots/. "$out/" || true
adb logcat -d -s Screenshots:W AndroidRuntime:E > "$out/logcat.txt" || true
