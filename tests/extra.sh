adb shell input keyevent 4
sleep 2
shot returned
tap 'Settings'
shot settings
tap 'Player & audio'
shot audio
tap 'Playback controls'
shot controls
adb shell input keyevent 4
sleep 1
adb shell input keyevent 4
sleep 1
tap 'Appearance'
shot appearance
adb shell input keyevent 4
sleep 1
adb shell input keyevent 4
sleep 1
tap 'Song options'
shot options
adb shell input keyevent 4
sleep 1
adb shell input keyevent 3
sleep 3
adb shell dumpsys media_session |grep -E 'PlaybackState.*state=3'
if adb logcat -d -b crash|grep -q FATAL;then exit 1;fi
adb shell am start -W -n "$PKG/org.grimmoir.lunera.MainActivity"
sleep 3
tap 'Settings'
tap 'Software Update'
shot updates
tap 'Check for updates'
sleep 4
adb shell uiautomator dump /sdcard/update.xml
if adb exec-out cat /sdcard/update.xml | grep -q "check for.*updates"; then
    adb shell input keyevent 4
    sleep 3
    tap "Check for updates"
fi
sleep 8
shot result
adb logcat -d |grep -Ei "UpdateCheck|SSLHandshake|certpath|UnknownHostException|HTTP 403" |tail -8 || true
adb shell uiautomator dump /sdcard/result.xml
adb exec-out cat /sdcard/result.xml | python3 -c 'import sys,xml.etree.ElementTree as E; labels=[n.get("text","") for n in E.parse(sys.stdin).iter("node")];print("Result",labels);assert any("on the latest version" in s for s in labels)'
if adb logcat -d -b crash|grep -q FATAL;then exit 1;fi
