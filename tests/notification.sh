set -euo pipefail
source tests/fixtures.sh
adb install -g app.apk
prepare_library
tap Music
tap Apply
tap 'Check(.wav)?'
sleep 2
adb shell input keyevent 3
sleep 1
adb shell input swipe 500 0 500 1650 500
sleep 2
shot shade
adb shell dumpsys notification|grep -iE 'org.grimmoir|RemoteViews'|head -20 || true
tap Pause
adb shell dumpsys media_session|grep 'PlaybackState.*state=2'
shot paused
tap Play
adb shell dumpsys media_session|grep 'PlaybackState.*state=3'
tap Next
sleep 2
shot next
tap 'Check(.wav)?'
sleep 1
adb shell input keyevent 127
sleep 1
shot opened
adb shell uiautomator dump /sdcard/view.xml
adb exec-out cat /sdcard/view.xml |grep 'Now playing' >/dev/null
adb shell input keyevent 26
sleep 2
adb shell input keyevent 26
sleep 2
shot locked
if adb logcat -d -b crash|grep FATAL;then exit 1;fi
