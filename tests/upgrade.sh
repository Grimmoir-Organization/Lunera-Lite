set -euo pipefail
head -29 tests/base.sh >/tmp/start.sh
source /tmp/start.sh
adb install -g old.apk
sed -n '/^adb push /,/^shot library/p' tests/base.sh >/tmp/library.sh
source /tmp/library.sh
tap 'Check(.wav)?'
sleep 4
adb shell dumpsys meminfo "$PKG"|grep TOTAL
adb shell am force-stop "$PKG"
adb install -r -g app.apk
adb shell am start -W -n "$PKG/.Library"
sleep 4
shot upgraded
tap 'Check(.wav)?'
tap 'Open player'
shot player
adb shell dumpsys media_session|grep 'PlaybackState.*state=3'
adb shell dumpsys meminfo "$PKG"|grep TOTAL
if adb logcat -d -b crash|grep -q FATAL;then exit 1;fi
