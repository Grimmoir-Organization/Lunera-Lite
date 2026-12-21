set -euo pipefail
source scripts/device/fixtures.sh
gh release download v1.0.0-build.18 -p Lunera-Lite-1.0.0.apk -O previous.apk
echo "41ddb479274ffbf0732e5a217712facc81b6ebf6ea2d74f7c06daf2b5d9d58d1  previous.apk" | sha256sum -c -
adb install -g previous.apk
prepare_library
tap Music
tap Apply
tap 'Check(.wav)?'
adb shell input keyevent 127
adb shell am force-stop "$PKG"
adb install -r app.apk
adb shell dumpsys package "$PKG" | grep 'versionCode=22 '
adb shell am start -W -n "$PKG/.Library"
sleep 4
shot installed
tap OK
grep -q 'Listening Insights' /tmp/view.xml
grep -q '1.1.0' /tmp/view.xml
adb shell am force-stop "$PKG"
adb shell am start -W -n "$PKG/.Library"
sleep 3
tap 'Check(.wav)?'
adb shell dumpsys media_session | grep 'PlaybackState.*state=3'
if adb logcat -d -b crash|grep FATAL;then exit 1;fi
