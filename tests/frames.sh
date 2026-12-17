#!/usr/bin/env bash
# Run from the repository root on a disposable Android 6 emulator host.
# Inputs are the previously published old.apk and the candidate app.apk.
set -eu
sed '/^if \[ -f old.apk/,$d' tests/check.sh > /tmp/boot.sh
source /tmp/boot.sh
measure() {
    adb shell dumpsys gfxinfo "$PKG" reset >/dev/null
    sleep 8
    echo "Sample $version $1"
    adb shell dumpsys gfxinfo "$PKG" | grep -E 'Total frames rendered:|Janky frames:'
}
# Use the same steps, media file and emulator for each clean install.
sed -n '/^adb push /,$p' tests/check.sh |sed -e 's/^shot \([a-z]*\)$/echo "Screen \1"/' -e '/^echo "Screen library"/a measure library' -e '/^echo "Screen mini"/a measure mini' -e '/^echo "Screen player"/a measure player' >/tmp/sample.sh
for version in old app; do
    adb install -g "$version.apk"
    source /tmp/sample.sh
    adb shell dumpsys media_session | grep 'PlaybackState.*state=3'
    adb uninstall "$PKG"
done
