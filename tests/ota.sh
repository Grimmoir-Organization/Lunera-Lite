set -euo pipefail
source tests/fixtures.sh
adb install -g app.apk
adb shell dumpsys package "$PKG" | grep "versionCode=12 "
# Disposable emulator only, allow the system installer to accept an external APK.
adb shell settings put secure install_non_market_apps 1
url=https://github.com/Grimmoir-Organization/Lunera-Lite/releases/download/v1.0.0-build.13/Lunera-Lite-1.0.0.apk
curl -fsSL "$url" -o candidate.apk
adb push candidate.apk /data/local/tmp/candidate.tmp
adb push candidate.apk /data/local/tmp/candidate.apk
jar=$(find "$ANDROID_HOME/platforms" -name android.jar |sort -V|tail -1)
d8=$(find "$ANDROID_HOME/build-tools" -name d8|sort -V|tail -1)
javac -source 8 -target 8 -cp "$jar" Probe.java
"$d8" --min-api 23 --lib "$jar" --output probe.jar Probe.class
adb push probe.jar /data/local/tmp/
timeout 45 adb shell CLASSPATH=/data/local/tmp/probe.jar app_process / Probe "$url" || true
prepare_library
tap Music
tap Apply
tap Settings
tap 'Software Update'
curl -sS -D - -o /dev/null https://api.github.com/repos/Grimmoir-Organization/Lunera-Lite/releases | grep -Ei "HTTP/|x-ratelimit" || true
for i in {1..4};do
  tap "Check for updates"
  sleep 10
  adb shell uiautomator dump /sdcard/view.xml
  adb exec-out cat /sdcard/view.xml >/tmp/update.xml
  if grep -q "Update available" /tmp/update.xml;then break;fi
  grep -oE ".{0,15}(latest version|reach GitHub|Checking GitHub).{0,25}" /tmp/update.xml || true
  sleep 8
done
shot update
tap "Update & install"
sleep 22
shot installer
adb shell dumpsys window windows | grep mCurrentFocus
adb shell dumpsys package "$PKG"|grep versionCode
adb logcat -d |grep -Ei 'PackageParser|PackageInstaller|upgrade.tmp|ActivityNotFound|Failed to parse'|tail -12 || true
adb shell uiautomator dump /sdcard/view.xml; adb exec-out cat /sdcard/view.xml >/tmp/check.xml
if grep -q "verification failed" /tmp/check.xml;then tap "Check for updates";sleep 6;tap "Update & install";sleep 15;fi
tap Install
sleep 6
adb shell dumpsys package "$PKG"|grep 'versionCode=13 '
adb shell am start -W -n "$PKG/.Library"
sleep 3
tap 'Check(.wav)?'
adb shell dumpsys media_session|grep 'PlaybackState.*state=3'
if adb logcat -d -b crash|grep FATAL;then exit 1;fi
