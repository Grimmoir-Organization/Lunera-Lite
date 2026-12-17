adb shell input keyevent 4
sleep 2
shot returned
tap 'Settings'
shot settings
tap 'Player & audio'
shot audio
tap 'Playback controls'
shot controls
adb shell input keyevent 4
sleep 1
adb shell input keyevent 4
sleep 1
tap 'Appearance'
shot appearance
adb shell input keyevent 4
sleep 1
adb shell input keyevent 4
sleep 1
tap 'Song options'
shot options
adb shell input keyevent 4
sleep 1
adb shell input keyevent 3
sleep 3
adb shell dumpsys media_session |grep -E 'PlaybackState.*state=3'
if adb logcat -d -b crash|grep -q FATAL;then exit 1;fi
