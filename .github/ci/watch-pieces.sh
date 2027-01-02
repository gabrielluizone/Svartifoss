#!/bin/bash
# One part of the measurement, on the emulator that is running.
part=$1
test=part$part
class=LayoutPiecesDeviceTest
case "$part" in customized|published) test=$part; class=CustomizedLayoutsDeviceTest;; esac
mkdir -p out
adb shell settings put global hide_error_dialogs 1
adb shell settings put global anr_show_background 0
sleep 20
adb root || true
sleep 3
adb shell input keyevent KEYCODE_HOME
adb shell rm -rf /data/local/tmp/svtfs-screenshots
for apk in $(find apks -name '*.apk'); do adb install -r -g "$apk"; done
runner=$(adb shell pm list instrumentation | grep -i svartifoss | head -1 | sed 's/instrumentation:\([^ ]*\).*/\1/' | tr -d '\r')
echo "runner $runner"
adb shell am instrument -w -e class "com.svartifoss.snfell.watch.screenshots.$class#$test" "$runner" > "out/instrument_$part.txt" 2>&1 || true
adb pull /data/local/tmp/svtfs-screenshots/. out/ || true
adb logcat -d -s Screenshots:W AndroidRuntime:E > "out/logcat_$part.txt" || true
cat "out/instrument_$part.txt"
