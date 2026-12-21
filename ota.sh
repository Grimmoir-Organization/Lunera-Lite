set -euo pipefail
source scripts/device/fixtures.sh
gh release download v1.1.0-build.22 -p Lunera-Lite-1.1.0.apk -O previous.apk
echo "d2eaa338ede41782fa200c9359d18bd4fe1a9dd6222a0e817c4680de2f20da38  previous.apk" | sha256sum -c -
adb install -g previous.apk
adb shell settings put secure install_non_market_apps 1
prepare_library
sleep 8
adb shell uiautomator dump /sdcard/view.xml
adb exec-out cat /sdcard/view.xml >/tmp/start.xml
if grep -q "Update available" /tmp/start.xml; then tap Later; fi
tap Music
tap Apply
tap Settings
tap 'Software Update'
for i in {1..4};do
  tap "Check for updates"
  sleep 10
  adb shell uiautomator dump /sdcard/view.xml
  adb exec-out cat /sdcard/view.xml >/tmp/update.xml
  if grep -q "Update available" /tmp/update.xml;then break;fi
  sleep 8
done
tap "Update & install"
sleep 20
tap 'Install|Next'
sleep 7
adb shell dumpsys package "$PKG"|grep 'versionCode=24 '
adb shell am start -W -n "$PKG/.Library"
sleep 3
tap OK
grep -q "Smaller future updates" /tmp/view.xml
adb shell am force-stop "$PKG"
adb shell am start -W -n "$PKG/.Library"
sleep 3
tap 'Check(.wav)?'
adb shell dumpsys media_session|grep 'PlaybackState.*state=3'
if adb logcat -d -b crash|grep FATAL;then exit 1;fi
