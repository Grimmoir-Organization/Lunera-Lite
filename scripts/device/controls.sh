set -euo pipefail
source scripts/device/fixtures.sh
adb install -g app.apk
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
tap "Volume level"
tap 'Volume up'
gesture drag 'Media volume'
shot volume
tap High
if grep -q 'Edit device' /tmp/view.xml;then exit 1;fi
gesture hold 'This phone'
shot editor
tap Music
tap Done
tap Done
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
