#!/bin/bash
set -euo pipefail
pkg=org.grimmoir.luneralite
cp Lunera-Lite-1.0.1.apk /tmp/lite.apk
echo "ea9d048eaabe7b0d5629e52c39343c7ee186fd37fe46aea157fd114a3bde5e1a  /tmp/lite.apk" | sha256sum -c -
curl -fsSL https://github.com/Grimmoir-Organization/Lunera-Lite/releases/download/v1.0.0-rebuild.1/Lunera-Lite-1.0.0.apk -o /tmp/old.apk
python3 - <<'PY'
import wave
with wave.open('/tmp/Check.wav','wb') as f:
    f.setparams((1,2,16000,0,'NONE','NONE'))
    f.writeframes(bytes(32000*120))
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
adb install -g /tmp/old.apk
adb install -r /tmp/lite.apk
adb push /tmp/Check.wav /sdcard/Music/Check.wav
adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Music/Check.wav
sleep 3
adb shell content query --uri content://media/external/audio/media --projection title:is_music
adb logcat -c
adb shell am start -W -n "$pkg/.Library"
sleep 2
tap(){
  adb shell rm -f /sdcard/view.xml
  adb shell uiautomator dump /sdcard/view.xml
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
  sleep 1
  adb shell dumpsys window windows | grep mCurrentFocus | grep luneralite
}
back(){ adb shell input keyevent 4; sleep 1; }
tap More
tap "Last crash report"
tap Find
tap Cancel
tap Folders
tap Music
back
tap Playlists
tap Favourites
tap History
tap Songs
tap "Song options"
tap "Add favourite"
tap Favourites
tap Check
adb shell dumpsys media_session | grep -E 'PlaybackState|luneralite'
tap "Play or pause"
tap "Open player"
tap Play
sleep 1
adb shell input keyevent 127
sleep 1
tap Play
adb shell input keyevent 127
sleep 1
tap Next
adb shell input keyevent 127
sleep 1
tap Queue
back
back
tap "Play or pause"
adb shell input keyevent 3
sleep 3
adb shell dumpsys media_session | grep -E 'PlaybackState.*state=3'
adb shell am start -W -n "$pkg/.Library"
tap More
tap "Stop playback"
adb logcat -d -b crash
if adb logcat -d -b crash | grep -q "FATAL EXCEPTION"; then exit 1; fi
