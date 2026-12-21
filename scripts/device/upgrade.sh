set -euo pipefail
source scripts/device/fixtures.sh
gh release download v1.1.0-build.22 -p Lunera-Lite-1.1.0.apk -O previous.apk
echo "d2eaa338ede41782fa200c9359d18bd4fe1a9dd6222a0e817c4680de2f20da38  previous.apk" | sha256sum -c -
adb install -g previous.apk
prepare_library
tap Music
tap Apply
tap 'Check(.wav)?'
adb shell input keyevent 127
adb shell am force-stop "$PKG"
adb install -r app.apk
adb shell dumpsys package "$PKG" | grep 'versionCode=23 '
adb shell am start -W -n "$PKG/.Library"
sleep 4
shot installed
tap OK
grep -q 'Audio devices' /tmp/view.xml
grep -q '1.1.1' /tmp/view.xml
adb shell am force-stop "$PKG"
adb shell am start -W -n "$PKG/.Library"
sleep 3
tap 'Check(.wav)?'
adb shell dumpsys media_session | grep 'PlaybackState.*state=3'
if adb logcat -d -b crash|grep FATAL;then exit 1;fi
