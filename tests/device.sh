#!/bin/bash
set -euo pipefail
pkg=org.grimmoir.luneralite
cp Lunera-Lite-1.0.0.apk /tmp/lite.apk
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
adb shell am start -W -n "$pkg/.Library"
sleep 2
tap(){
  sleep 0.4
  adb shell rm -f /sdcard/view.xml
  adb shell uiautomator dump /sdcard/view.xml | grep -q "dumped to"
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
shot(){
  echo "SNAP-$1"
  adb exec-out screencap -p | base64 -w 3000
  echo "END-$1"
}
# Use an emulator screenshot as a local picker fixture.
adb shell screencap -p /sdcard/Pictures/LiteFixture.png
adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/LiteFixture.png
sleep 2
tap Settings
tap Appearance
tap "Custom image background"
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
shot picker
tap Rotate
tap Apply
sleep 1
adb shell am force-stop "$pkg"
adb shell am start -W -n "$pkg/.Library"
sleep 2
tap Settings
tap Appearance
shot reloaded
tap "Edit background"
tap Cancel
tap Appearance
tap "Reset background"
adb logcat -d -b crash
if adb logcat -d -b crash | grep -q "FATAL EXCEPTION"; then exit 1; fi
