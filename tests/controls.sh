set -euo pipefail
source tests/fixtures.sh
adb install -g app.apk
prepare_library
tap Music
tap Apply
tap 'Check(.wav)?'
adb shell input keyevent 127
sleep 1
tap 'Open player'
shot player
tap 'Audio output'
if grep -q 'Media volume' /tmp/view.xml;then exit 1;fi
shot devices
tap "Volume level"
tap 'Volume up'
shot volume
tap High
tap 'Edit device'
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
