#!/bin/bash
set -euo pipefail
pkg=$(sed -n 's/^liteId=//p' gradle.properties)
if [ -f app.apk ]; then cp app.apk /tmp/lite.apk;else
bash build.sh
keytool -genkeypair -keystore /tmp/test.p12 -alias test -storepass android -keyalg RSA -validity 2 -dname CN=Test
"$ANDROID_HOME/build-tools/36.0.0/apksigner" sign --ks /tmp/test.p12 --ks-pass pass:android --out /tmp/lite.apk build/unsigned.apk
fi
python3 - <<'PY'
import wave
with wave.open('/tmp/Check.wav','wb') as f:
    f.setparams((1,2,16000,0,'NONE','NONE'))
    f.writeframes(bytes(32000*240))
PY
timeout 180 adb wait-for-device
for x in {1..100}; do
  if adb shell getprop sys.boot_completed | grep -q 1; then break; fi
  sleep 2
done
adb shell getprop ro.build.version.sdk
adb shell input keyevent 82
adb shell wm size 720x1280
adb shell wm density 320
adb install -g /tmp/lite.apk
adb push /tmp/Check.wav /sdcard/Music/Check.wav
adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Music/Check.wav
sleep 3
adb shell content query --uri content://media/external/audio/media --projection title:is_music
adb logcat -c
adb shell am start -W -n "$pkg/org.grimmoir.luneralite.Library"
sleep 2
tap(){
  sleep 0.4
  adb shell rm -f /sdcard/view.xml
  for attempt in {1..4}; do
    if adb shell uiautomator dump /sdcard/view.xml | grep "dumped to"; then break; fi
    sleep 1
  done
  adb exec-out cat /sdcard/view.xml > /tmp/view.xml
  read -r x y < <(python3 - "$1" <<'PY'
import sys,re,xml.etree.ElementTree as ET
nodes=list(ET.parse('/tmp/view.xml').iter('node'))
print([n.get('text') for n in nodes if n.get('text')],file=sys.stderr)
for n in nodes:
    if sys.argv[1] in [n.get('text'),n.get('content-desc')]:
        a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')))
        print((a+c)//2,(b+d)//2)
        break
PY
)
  echo "Tap $1 $x $y"
  adb shell input tap "$x" "$y"
  sleep 0.6
  adb shell dumpsys window windows | grep mCurrentFocus
}
back(){ adb shell input keyevent 4; sleep 1; }
shot(){ echo "SNAP-$1";adb exec-out screencap -p | base64 -w 3000;echo "END-$1"; }
tap Music
tap Apply
shot library
tap Settings
shot settings
tap Appearance
tap "Themes & colors"
tap Light
sleep 1
tap Folders
tap Music
tap "Edit banner"
tap Teal
tap "Edit banner"
tap "Restore automatic banner"
back
tap Playlists
tap Favourites
tap History
tap Songs
tap "Song options"
tap "Add favourite"
tap Playlists
tap Favourites
tap Check
tap "Play or pause"
shot mini
tap Songs
tap "Focus playing song"
tap "Open player"
shot player
tap "Player options"
tap "Play speed & pitch"
tap Apply
tap "Audio output"
tap "Volume level"
tap "Volume up"
tap Done
tap "Sleep timer"
tap Cancel
tap Equalizer
back
tap "Details"
back
tap "Repeat off"
tap Play
sleep 1
adb shell dumpsys media_session | grep "PlaybackState.*state=3"
# The live seek clock prevents Android 6 UIAutomator from reaching idle. Reuse Play coordinates.
adb shell input tap "$x" "$y"
sleep 1
adb shell dumpsys media_session | grep "PlaybackState.*state=2"
tap Next
adb shell input keyevent 127
sleep 1
tap Lyrics
back
tap "Audio output"
back
tap Queue
tap "Saved queues"
tap Queue
back
back
tap "Play or pause"
adb shell input keyevent 3
sleep 3
adb shell dumpsys media_session | grep -E 'PlaybackState.*state=3'
adb shell am start -W -n "$pkg/org.grimmoir.luneralite.Library"
adb shell input keyevent 127
sleep 1
tap "Open player"
tap "Player options"
tap "Playback controls"
tap "Keep screen on"
tap "Keep screen on"
back
tap "Player options"
tap "Stop playback"
tap Find
sleep 1
adb shell input text Check
tap "Next match"
tap Cancel
adb shell am force-stop "$pkg"
adb shell am start -W -n "$pkg/org.grimmoir.luneralite.Library"
sleep 2
tap "Open player"
tap "Repeat all"
back
# Use an emulator screenshot as a local picker fixture.
adb shell screencap -p /sdcard/Pictures/LiteFixture.png
adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/LiteFixture.png
sleep 2
tap Settings
tap Appearance
tap "Custom image background"
tap "Custom image background"
pick_fixture(){
sleep 2
adb shell uiautomator dump /sdcard/view.xml
adb exec-out cat /sdcard/view.xml > /tmp/picker.xml
read -r x y < <(python3 - <<'PY'
import re,sys,xml.etree.ElementTree as E
nodes=list(E.parse('/tmp/picker.xml').iter('node'))
print([(a.get('text'),a.get('resource-id')) for a in nodes],file=sys.stderr)
for n in nodes:
    if 'LiteFixture' in str(n.get('text')) or n.get('resource-id','').endswith('icon_thumb'):
        a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')))
        print((a+c)//2,(b+d)//2)
        break
PY
)
adb shell input tap "$x" "$y"
sleep 2
}
pick_fixture
tap Rotate
tap Apply
sleep 1
adb shell am force-stop "$pkg"
adb shell am start -W -n "$pkg/org.grimmoir.luneralite.Library"
sleep 2
tap Settings
tap Appearance
tap "Custom image background"
tap "Edit background"
tap Cancel
tap Appearance
tap "Custom image background"
tap "Reset background"
adb logcat -d -b crash
if adb logcat -d -b crash | grep -q "FATAL EXCEPTION"; then exit 1; fi
tap Folders
tap Music
tap "Edit banner"
tap "Choose photo"
pick_fixture
tap "Edit banner"
adb shell uiautomator dump /sdcard/view.xml
adb exec-out cat /sdcard/view.xml > /tmp/banner.xml
grep -q "Change photo" /tmp/banner.xml
tap "Restore automatic banner"
back
tap Songs
tap Settings
tap Appearance
tap "Themes & colors"
tap Dark
sleep 2
tap "Open player"
back
if adb logcat -d -b crash | grep -q "FATAL EXCEPTION"; then exit 1; fi
