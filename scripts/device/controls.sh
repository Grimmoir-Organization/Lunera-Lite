set -euo pipefail
source scripts/device/fixtures.sh
adb install -g app.apk
if [ "${TEST:-}" = compact ]; then adb shell wm size 640x1136; adb shell wm density 320; fi
prepare_library
tap Music
tap Apply
tap 'Check(.wav)?'
adb shell input keyevent 127
sleep 1
tap 'Open player'
shot player
gesture drag Seek
adb shell dumpsys media_session | grep PlaybackState
sleep 2
shot seek
tap 'Audio output'
if grep -q 'Media volume' /tmp/view.xml;then exit 1;fi
shot devices
tap Automatic
grep -q 'Media volume' /tmp/view.xml
grep -q 'Phone speaker' /tmp/view.xml
adb shell input keyevent 24
sleep 1
tap 'Volume up'
gesture drag 'Media volume'
shot volume
tap 'Audio options…'
shot options
tap High
if grep -q 'Edit device' /tmp/view.xml;then exit 1;fi
tap Done
gesture hold 'Phone speaker'
shot editor
tap Music
tap Done
adb shell input keyevent 4
tap 'Sleep timer'
shot timer
tap 'Finish the song after the timer'
tap OK
tap 'Sleep timer'
shot running
tap 'Turn off'
tap 'Sleep timer'
tap Cancel
adb shell dumpsys package "$PKG"|grep versionCode
if adb logcat -d -b crash|grep FATAL;then exit 1;fi
