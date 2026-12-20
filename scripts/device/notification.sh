set -euo pipefail
source scripts/device/fixtures.sh
adb install -g app.apk
adb shell wm size 720x1280
adb shell wm density 320
if [ "${TEST:-notification}" = cover ]; then
  if ! command -v ffmpeg;then sudo apt-get update -qq;sudo apt-get install -y -qq ffmpeg >/tmp/install.log;fi
  ffmpeg -loglevel error -f lavfi -i "testsrc=size=500x500:rate=1" -frames:v 1 -threads 1 /tmp/cover.jpg
  ffmpeg -loglevel error -i /tmp/Check.wav -i /tmp/cover.jpg -map 0:a -map 1:v -c:a libmp3lame -c:v copy -metadata title=Moonlight -metadata artist=Grimmoir -metadata album=Test -id3v2_version 3 -disposition:v attached_pic /tmp/Album.mp3
  adb push /tmp/Album.mp3 /sdcard/Music/Album.mp3
  adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Music/Album.mp3
  sleep 3
fi
prepare_library
tap Music
tap Apply
if [ "${TEST:-notification}" = cover ];then tap Moonlight;else tap "Check(.wav)?";fi
sleep 2
if [ "${TEST:-notification}" = lock ];then
  adb shell settings put secure lock_screen_show_notifications 1
  adb shell settings put secure lock_screen_allow_private_notifications 1
  adb shell settings put global stay_on_while_plugged_in 0
  adb shell settings put secure lock_screen_lock_after_timeout 0
  adb shell am start -W -a android.settings.SECURITY_SETTINGS
  sleep 1
  shot security
  tap "Screen lock"
  shot choices
  tap "Swipe"
  sleep 2
  adb shell input keyevent 3
  sleep 1
  adb shell input keyevent KEYCODE_SLEEP
  sleep 6
  adb shell input keyevent KEYCODE_WAKEUP
  sleep 5
  adb shell dumpsys power |grep -Ei "Wakefulness|Display Power" || true
  timeout 20 adb shell screencap -p /sdcard/lock.png
  adb pull /sdcard/lock.png /tmp/lock.png
  echo SNAP-lock
  base64 -w 3000 /tmp/lock.png
  echo END-lock
  timeout 20 adb shell uiautomator dump /sdcard/view.xml
  adb exec-out cat /sdcard/view.xml >/tmp/lock.xml
  grep -oE 'text="[^"]+"|content-desc="[^"]+"' /tmp/lock.xml|head -30 || true
  grep -q 'Check' /tmp/lock.xml
  exit 0
fi
adb shell input keyevent 3
sleep 1
adb shell input swipe 350 1 350 1040 500
sleep 2
shot shade
if [ "${TEST:-notification}" = cover ];then exit 0;fi
adb shell dumpsys notification|grep -iE 'org.grimmoir|RemoteViews'|head -20 || true
tap Pause
adb shell dumpsys media_session|grep 'PlaybackState.*state=2'
shot paused
tap Play
adb shell dumpsys media_session|grep 'PlaybackState.*state=3'
tap Next
sleep 2
shot next
if [ "${TEST:-notification}" = cover ];then tap Moonlight;else tap "Check(.wav)?";fi
sleep 1
adb shell input keyevent 127
sleep 1
shot opened
adb shell uiautomator dump /sdcard/view.xml
adb exec-out cat /sdcard/view.xml |grep 'Now playing' >/dev/null
if adb logcat -d -b crash|grep FATAL;then exit 1;fi
