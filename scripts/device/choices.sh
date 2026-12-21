#!/usr/bin/env bash
set -euo pipefail
source scripts/device/fixtures.sh
adb install -g app.apk
back(){ adb shell input keyevent 4; sleep 1; }
if [ "$TEST" = destinations ]; then
  adb shell mkdir -p /sdcard/Music/Albums
  adb push /tmp/Check.wav /sdcard/Music/Albums/Focus.wav
  adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Music/Albums/Focus.wav
fi
if [ "$TEST" = sort ]; then
  adb shell mkdir -p /sdcard/Music
  adb push /tmp/Check.wav /sdcard/Music/Afterglow.wav
  for name in Afterglow Bloom Daylight Eclipse Fragments Gold Horizon Indigo Jupiter Kaleidoscope Luna Moonrise Neon Orbit; do
    if [ "$name" != Afterglow ]; then adb shell cp /sdcard/Music/Afterglow.wav "/sdcard/Music/$name.wav"; fi
    adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file:///sdcard/Music/$name.wav"
  done
fi
prepare_library
tap Music
if [ "$TEST" = destinations ]; then tap Albums; fi
tap Apply
if [ "$TEST" = sort ]; then
  tap 'Afterglow(.wav)?'
  adb shell input keyevent 127
  sleep 1
  tap 'Sort by'
  tap 'Date added'
  tap 'Sort by'
  tap Descending
  shot sort
  tap 'Play time'
  tap 'Sort by'
  shot duration
  tap 'Artist.*'
  grep -E 'text="Play time[^"]*"[^>]*selected="true"' /tmp/view.xml >/dev/null
  tap 'Sort by'
  tap 'Date added'
  adb shell am force-stop "$PKG"
  adb shell am start -W -n "$PKG/org.grimmoir.luneralite.Library"
  sleep 3
  tap 'Sort by'
  tap 'Name'
  grep -E 'text="Date added[^"]*"[^>]*selected="true"' /tmp/view.xml >/dev/null
  tap Settings
  tap Appearance
  tap 'Themes & colors'
  tap Dark
  sleep 2
  tap 'Sort by'
  shot dark
  back
elif [ "$TEST" = destinations ]; then
  tap 'Song options'
  shot actions
  tap 'Move to a folder'
  shot folder
  tap Albums
  tap Cancel
  tap 'Song options'
  tap 'Add to playlists'
  tap 'Create playlist'
  adb shell input text Roadtrip
  tap OK
  tap 'Song options'
  tap 'Add to playlists'
  shot playlists
  tap Roadtrip
  grep -q '1 track' /tmp/view.xml
else
  tap 'Song options'
  tap 'Add to a queue'
  tap 'New queue'
  adb shell input text Evening
  tap OK
  tap 'Song options'
  tap 'Add to a queue'
  shot addqueue
  tap Evening
  tap 'Check(.wav)?'
  adb shell input keyevent 127
  sleep 1
  tap 'Open player'
  tap Queue
  tap 'Saved queues'
  shot saved
  tap Evening
  grep -q '2 tracks' /tmp/view.xml
  adb shell dumpsys media_session | grep 'PlaybackState.*state=3'
fi
if adb logcat -d -b crash | grep FATAL; then exit 1; fi
