#!/usr/bin/env bash
# Run from the repository root on a disposable Android 6 emulator host.
# Inputs are the previously published old.apk and the candidate app.apk.
set -eu
sed '/^if \[ -f old.apk/,$d' tests/check.sh > /tmp/boot.sh
source /tmp/boot.sh
measure() {
    adb shell dumpsys gfxinfo "$PKG" reset >/dev/null
    local pid first last
    pid=$(adb shell ps | tr -d '\r' | awk -v name="$PKG" '$NF==name {print $2}')
    test -n "$pid"
    first=$(adb shell cat "/proc/$pid/stat" | awk '{print $14+$15}')
    sleep 8
    last=$(adb shell cat "/proc/$pid/stat" | awk '{print $14+$15}')
    echo "Sample $version $1 cpu_ticks=$((last-first))"
    adb shell dumpsys meminfo "$pid" | grep -E 'TOTAL|Graphics:' || true
    adb shell dumpsys gfxinfo "$PKG" | grep -E 'Total frames rendered:|Janky frames:' || true
}
# Stop the ticking playback clock before reading the API 23 accessibility
# tree. Verify both media key events outside the measured intervals.
pause_for_dump() {
    measure player
    adb shell input keyevent 127
    sleep 2
    adb shell dumpsys media_session | grep 'PlaybackState.*state=2'
}
# Use the same steps, media file and emulator for each clean install.
sed -n '/^adb push /,$p' tests/check.sh |sed -e 's/^shot \([a-z]*\)$/echo "Screen \1"/' -e '/^echo "Screen library"/a measure library' -e '/^echo "Screen mini"/a measure mini' -e '/^echo "Screen player"/a pause_for_dump' >/tmp/sample.sh
for version in old app; do
    adb install -g "$version.apk"
    source /tmp/sample.sh
    adb shell input keyevent 126
    sleep 2
    adb shell dumpsys media_session | grep 'PlaybackState.*state=3'
    adb shell input keyevent 3
    sleep 4
    measure background
    adb shell dumpsys media_session | grep 'PlaybackState.*state=3'
    adb uninstall "$PKG"
done
