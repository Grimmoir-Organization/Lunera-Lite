#!/usr/bin/env bash
# Disposable API 23 emulator only. Reuse normal onboarding with a populated Music folder.
set -euo pipefail
if ! command -v ffmpeg >/dev/null; then
    sudo apt-get update -qq
    sudo apt-get install -y -qq ffmpeg >/tmp/install.log
fi
mkdir -p /tmp/tracks
ffmpeg -loglevel error -f lavfi -i 'anullsrc=r=22050:cl=mono' -t 120 -b:a 32k /tmp/audio.mp3
ffmpeg -loglevel error -f lavfi -i 'testsrc=size=4096x4096:rate=1' -frames:v 1 -threads 1 /tmp/cover.jpg
ffmpeg -loglevel error -i /tmp/audio.mp3 -i /tmp/cover.jpg -map 0:a -map 1:v -c copy -id3v2_version 3 -disposition:v attached_pic /tmp/embedded.mp3
for n in $(seq -w 1 96); do
    if ((10#$n <= 16)); then src=embedded; else src=audio; fi
    cp "/tmp/$src.mp3" "/tmp/tracks/Track$n.mp3"
done
sed '/^if \[ -f old.apk/,$d' tests/base.sh >/tmp/start.sh
source /tmp/start.sh
adb shell mkdir -p /sdcard/Music
adb push /tmp/tracks/. /sdcard/Music/
adb shell 'for f in /sdcard/Music/Track*.mp3; do am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file://$f >/dev/null; done'
for i in {1..30}; do
    count=$(adb shell content query --uri content://media/external/audio/media --projection _id | grep -c 'Row:' || true)
    if [ "$count" -ge 96 ]; then break; fi
    sleep 2
done
echo "Stress MediaStore rows $count"
test "$count" -ge 96
adb install -g app.apk
sed -n '/^adb push /,/^shot welcome/p' tests/base.sh | sed 's/org.grimmoir.lunera.WelcomeActivity/.Library/' >/tmp/library.sh
source /tmp/library.sh
tap Music
tap Apply
shot library
for i in {1..3};do
  adb shell am force-stop "$PKG"
  adb shell am start -W -n "$PKG/.Library"
  sleep 3
  adb shell dumpsys meminfo "$PKG"|grep TOTAL
done
adb shell dumpsys gfxinfo "$PKG" reset >/dev/null
sleep 8
adb shell dumpsys gfxinfo "$PKG"|grep -E 'Total frames|Janky frames' || true
tap 'Track01(.mp3)?'
tap 'Open player'
for i in {1..10};do adb shell input keyevent 87;sleep 0.6;done
sleep 2
shot player
adb shell dumpsys media_session|grep 'PlaybackState.*state=3'
adb shell dumpsys meminfo "$PKG"|grep TOTAL
if adb logcat -d -b crash|grep -q FATAL;then exit 1;fi
