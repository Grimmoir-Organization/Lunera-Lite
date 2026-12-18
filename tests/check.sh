#!/bin/bash
set -euo pipefail
export ANDROID_AVD_HOME="$HOME/.android/avd"
mkdir -p "$ANDROID_AVD_HOME"
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/emulator:$PATH"
sudo setfacl -m u:"$USER":rw /dev/kvm
target="system-images;android-$API;default;$ABI"
if [ "$API" = 30 ];then target="system-images;android-30;google_apis;x86_64";fi
sdkmanager "platform-tools" "$target" "emulator" > /tmp/sdk.log || { tail -c 1300 /tmp/sdk.log; exit 1; }
echo no | avdmanager create avd --name lite --package "$target"
sed -i -E "/^hw.lcd.(height|width|density) *=/d" "$ANDROID_AVD_HOME/lite.avd/config.ini"
printf "\nhw.lcd.width=1080\nhw.lcd.height=1920\nhw.lcd.density=480\n" >> "$ANDROID_AVD_HOME/lite.avd/config.ini"
emulator -avd lite -skin 1080x1920 -no-window -noaudio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 2048 > /tmp/emulator.log 2>&1 &
trap 'tail -6 /tmp/emulator.log; timeout 10 adb logcat -d -b crash |head -90; timeout 10 adb logcat -d |grep -E "AndroidRuntime|FATAL|CrashHandler|NoSuchMethod|NoClassDefFound|VerifyError|linker:|UnsatisfiedLink" | tail -70' EXIT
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
if [ -f old.apk ];then adb install -g old.apk;fi
adb install -r -g app.apk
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
adb shell am start -W -n "$PKG/org.grimmoir.lunera.WelcomeActivity"
sleep 7
shot(){
  echo "SNAP-$1"
  adb exec-out screencap -p | base64 -w 3000
  echo "END-$1"
}
tap(){
  sleep 1
  adb shell rm -f /sdcard/view.xml
  adb shell uiautomator dump /sdcard/view.xml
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
tap Next
tap 'Music folders'
shot folders
tap 'Music'
tap 'Done · 1 folders'
tap 'Get Started'
sleep 7
shot library
tap 'Check(.wav)?'
sleep 4
shot mini
adb shell dumpsys media_session|grep 'PlaybackState'
adb shell input tap 270 1580
sleep 3
shot player
# API 23 can return a null accessibility root on the first dump.
adb shell rm -f /sdcard/player.xml
for attempt in {1..5}; do
    adb shell uiautomator dump /sdcard/player.xml || true
    if adb exec-out cat /sdcard/player.xml > /tmp/player.xml && grep -Ei "sleep timer|repeat off|equalizer" /tmp/player.xml >/dev/null; then break; fi
    sleep 2
done
grep -Ei "sleep timer|repeat off|equalizer" /tmp/player.xml >/dev/null
adb shell dumpsys window |grep mCurrentFocus || true
if adb logcat -d -b crash|grep -q FATAL;then exit 1;fi
