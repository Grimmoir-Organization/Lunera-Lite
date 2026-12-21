set -euo pipefail
source scripts/device/fixtures.sh
adb install -g app.apk
adb shell wm size 720x1280
adb shell wm density 320
if [ "$TEST" = insights ] || [ "$TEST" = night ]; then
    adb shell mkdir -p /sdcard/Music
    for name in 'Rain on Glass' 'Midnight Drive'; do
        adb push /tmp/Check.wav "/sdcard/Music/$name.wav"
        adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file:///sdcard/Music/${name// /%20}.wav"
    done
fi
prepare_library
tap Music
tap Apply
tap 'Check(.wav)?'
sleep 2
adb shell input keyevent 127
sleep 1
back(){ adb shell input keyevent 4; sleep 1; }
if [ "$TEST" = insights ] || [ "$TEST" = night ]; then
    if [ "$TEST" = night ]; then
        tap Settings
        tap Appearance
        tap 'Themes & colors'
        tap Dark
        sleep 2
    fi
    for title in 'Midnight Drive' 'Rain on Glass'; do
        tap "$title(.wav)?"
        sleep 1
        adb shell input keyevent 127
    done
    tap Settings
    tap 'Listening Insights'
    shot "week$TEST"
    tap 'All time'
    shot "pulse$TEST"
    tap Today
    tap '7 days'
    adb shell input tap 100 726
    sleep 1
    shot "day$TEST"
    adb shell input swipe 360 965 360 310 400
    sleep 1
    tap Folders
    shot "folder$TEST"
    tap Artists
    grep -q '3 recent songs' /tmp/view.xml
    tap Songs
    grep -q "Unknown artist" /tmp/view.xml
    adb shell input swipe 360 965 360 310 400
    sleep 1
    shot "lower$TEST"
    back
elif [ "$TEST" = audio ]; then
    tap 'Open player'
    tap Equalizer
    shot eq
    adb shell uiautomator dump /sdcard/view.xml
    if adb exec-out cat /sdcard/view.xml|grep -q 'Bright';then
        tap 'Enable equalizer'
        tap Bass
        tap Voice
        shot curve
        gesture drag '[0-9]+ Hz'
        shot changed
        tap 'Reset to default'
        shot reset
        adb shell uiautomator dump /sdcard/view.xml
        adb exec-out cat /sdcard/view.xml > /tmp/reset.xml
        grep -q 'Enable equalizer' /tmp/reset.xml
    fi
    back
    tap 'Player options'
    shot menu
    tap 'Playback controls'
    tap 'Keep screen on'
    back
    tap 'Player options'
    tap 'Song transitions'
    back
    tap 'Player options'
    tap 'Stop playback'
elif [ "$TEST" = pages ];then
    tap Settings
    shot settings
    tap 'Software Update'
    if grep -q "Player &amp; audio" /tmp/view.xml;then exit 1;fi
    shot software
    tap 'What.s new in this version'
    shot news
    back
    back
    tap 'Listening Insights'
    shot usage
    back
    tap 'About Lunera'
    shot about
    tap 'Software Update'
else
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
    shot editor
    tap Rotate
    tap Flip
    tap Preview
    adb shell input tap 350 475
    sleep 1
    tap Reset
    tap Apply
    sleep 2
    adb shell am force-stop "$PKG"
    adb shell am start -W -n "$PKG/org.grimmoir.luneralite.Library"
    sleep 3
    tap Settings
    tap Appearance
    tap 'Custom image background'
    tap 'Edit background'
    tap Cancel
fi
if adb logcat -d -b crash|grep FATAL;then exit 1;fi
