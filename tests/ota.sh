set -euo pipefail
source tests/fixtures.sh
adb install -g app.apk
adb shell dumpsys package "$PKG" | grep "versionCode=12 "
# Disposable emulator only, allow the system installer to accept an external APK.
adb shell settings put secure install_non_market_apps 1
prepare_library
tap Music
tap Apply
tap Settings
tap 'Software Update'
tap 'Check for updates'
sleep 5
shot update
tap 'Update & install'
sleep 9
shot installer
adb shell dumpsys window windows | grep mCurrentFocus
adb shell dumpsys package "$PKG"|grep versionCode
adb logcat -d |grep -Ei 'PackageParser|PackageInstaller|upgrade.tmp|ActivityNotFound|Failed to parse'|tail -12 || true
tap Install
sleep 6
adb shell dumpsys package "$PKG"|grep 'versionCode=13 '
adb shell am start -W -n "$PKG/.Library"
sleep 3
tap 'Check(.wav)?'
adb shell dumpsys media_session|grep 'PlaybackState.*state=3'
if adb logcat -d -b crash|grep FATAL;then exit 1;fi
