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
sed '/^if \[ -f old.apk/,$d' tests/check.sh >/tmp/start.sh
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
sed -n '/^adb push /,/^shot library/p' tests/check.sh >/tmp/library.sh
versions=(app)
if [ -f old.apk ]; then versions=(old app); fi
for version in "${versions[@]}"; do
echo "Stress testing $version"
adb install -g "$version.apk"
source /tmp/library.sh
check_library() {
    for i in {1..12}; do
        adb shell uiautomator dump /sdcard/ready.xml || true
        adb exec-out cat /sdcard/ready.xml >/tmp/ready.xml || true
        if grep -qi '97 songs' /tmp/ready.xml && grep -qi 'Track01' /tmp/ready.xml; then return 0; fi
        sleep 2
    done
    grep -oE 'text="[^"]+"' /tmp/ready.xml | head -20
    return 1
}
check_library
for pass in 1 2 3; do
    adb shell am force-stop "$PKG"
    adb shell rm -f /sdcard/ready.xml
    adb shell am start -W -n "$PKG/org.grimmoir.lunera.MainActivity"
    sleep 4
    check_library
    echo "Stress cold start $pass passed"
    adb shell dumpsys meminfo "$PKG" |grep 'TOTAL:' || true
done
tap 'Track01(.mp3)?'
sleep 4
adb shell input tap 270 1580
sleep 4
shot cover
adb shell input tap 740 1235
sleep 2
adb shell dumpsys media_session | grep -E 'PlaybackState.*state=3, position=[5-9][0-9]{4}'
echo 'Stress seek passed'
for n in {1..10}; do adb shell input keyevent 87; sleep 0.4; done
sleep 4
adb shell dumpsys media_session |grep 'PlaybackState.*state=3'
adb shell dumpsys media_session |grep -E 'Track(0[2-9]|1[0-6])'
adb shell dumpsys meminfo "$PKG" | grep 'TOTAL:' || true
adb shell dumpsys window |grep 'mCurrentFocus.*MainActivity'
if adb logcat -d -b crash |grep FATAL;then exit 1;fi
echo 'Stress track changes passed'
adb uninstall "$PKG"
done
