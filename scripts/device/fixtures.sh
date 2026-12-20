PKG=$(sed -n 's/^liteId=//p' gradle.properties)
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
adb shell input keyevent 82
adb shell wm size
adb shell wm density
adb shell settings put system font_scale 1.0
prepare_library(){
adb push /tmp/Check.wav /sdcard/Music/Check.wav
adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Music/Check.wav
# Android 11 can insert the row before its is_music flag is assigned.
for attempt in {1..30}; do
  rows=$(adb shell content query --uri content://media/external/audio/media --projection title:is_music)
  echo "$rows"
  if grep -Eq 'title=Check.*is_music=1' <<<"$rows"; then break; fi
  if (( attempt % 5 == 0 )); then
    adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///storage/emulated/0/Music/Check.wav
  fi
  sleep 2
done
grep -Eq 'title=Check.*is_music=1' <<<"$rows"
adb logcat -c
adb shell am start -W -n "$PKG/org.grimmoir.luneralite.Library"
sleep 7
shot(){
  echo "SNAP-$1"
  adb exec-out screencap -p | base64 -w 3000
  echo "END-$1"
}
tap(){
  sleep 1
  adb shell rm -f /sdcard/view.xml
  timeout 25 adb shell uiautomator dump /sdcard/view.xml
  adb exec-out cat /sdcard/view.xml > /tmp/view.xml
  read -r x y < <(python3 - "$1" <<'PY'
import sys,re,xml.etree.ElementTree as ET
nodes=list(ET.parse('/tmp/view.xml').iter('node'))
print("UI ",[n.get('text') or n.get('content-desc') for n in nodes if n.get('text') or n.get('content-desc')],file=sys.stderr)
for n in nodes:
    if any(re.fullmatch(sys.argv[1],n.get(k,'').strip(),re.I) for k in ['text','content-desc']):
        a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')))
        print((a+c)//2,(b+d)//2)
        break
PY
)
  test -n "$x"
  echo "Tap $1 $x $y"
  adb shell input tap "$x" "$y"
  sleep 2
}
shot welcome
}
gesture(){
  adb shell uiautomator dump /sdcard/view.xml
  adb exec-out cat /sdcard/view.xml >/tmp/view.xml
  python3 - "$1" "$2" <<'PY'
import sys,re,subprocess,xml.etree.ElementTree as ET
for n in ET.parse('/tmp/view.xml').iter('node'):
    if sys.argv[1]=="drag" and not n.get("content-desc"): continue
    if any(re.fullmatch(sys.argv[2],n.get(k,'').strip(),re.I) for k in ['text','content-desc']):
        a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')))
        print('Gesture',sys.argv[2],a,b,c,d)
        x,y=(a+c)//2,(b+d)//2
        if sys.argv[1]=='drag':
            assert d-b>=96
            coords=[a+(c-a)//5,b+10,c-(c-a)//3,b+10,500]
        else: coords=[x,y,x,y,800]
        subprocess.check_call(['adb','shell','input','swipe',*map(str,coords)])
        break
else: sys.exit('Missing '+sys.argv[2])
PY
  sleep 2
}
