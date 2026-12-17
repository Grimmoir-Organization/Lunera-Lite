# Lunera Lite 1.0.0 validation

## Reference implementations

- [Android Music on Marshmallow](https://github.com/aosp-mirror/platform_packages_apps_music/blob/android-6.0.1_r1/src/com/android/music/MediaPlaybackActivity.java) removes pending refresh and album-art messages. Lite cancels its progress callback on pause or dismissal and ignores stale artwork results.
- [Android 6 playback service](https://github.com/aosp-mirror/platform_packages_apps_music/blob/android-6.0.1_r1/src/com/android/music/MediaPlaybackService.java) tracks transient focus loss. Lite resumes on focus gain only after a transient interruption.
- [Vanilla Music 1.1.0](https://github.com/vanilla-music/vanilla/blob/1.1.0/app/src/main/java/ch/blinkenlights/android/vanilla/PlaybackService.java) uses an idle state and releases playback resources. Lite uses one player and delegates the playback wake lock to MediaPlayer.

This comparison used public source code. No comparative APK energy benchmarks were conducted.

## Build checks

The Java sources compiled, D8 generated DEX 035, and queue tests passed including 5,150 random-selection checks. Static checks cover ZIP integrity, SDK and version metadata, absence of native libraries and internet permission, and selected platform method references. The Android 8 channel path and Android 10 thumbnail path are isolated behind SDK checks. These static checks are separate from the emulator tests.

Signed test APK SHA-256

```
2a7e8063c47719d5db7878f1a7f043c628a9732a43fa52dbd2805fb4ec03f1f5
```

Build Tools verified ZIP alignment and v1 signing for API 23, plus v2 and v3 for newer Android versions.

## Android 6 emulator

[Build 6 upgrade test](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50047091781) installs build 5, checks the APK digests and upgrades in place. The test covers banner colour, reset and photo selection, navigation, playback controls, queue, lyrics entry, search, restart with repeat restored, wallpaper editing and both themes. The local lyrics parser test checks plain text, timestamps, repeated lines and backwards seeking. The emulator uses a silent WAV. It cannot validate sound quality or Lenovo firmware.

[Signed build 5 upgrade test](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50001573335) installs the build 4 release and upgrades in place. Coverage includes the library song menu, favourites, Focus, Now Playing, speed and pitch dialog, volume controls, equalizer entry, Details, repeat, queue and saved queues, playback state after Home, Settings and the local image picker. The fixture is a generated WAV. Audio output quality, individual effect bands, ringtone changes, deleting and moving files, and backup recovery require separate checks.

The first development run caught a queue bounds error when adding the Saved queues shortcut. The regression test opens that shortcut and returns to the queue.

The GitHub Actions workflow boots a stock x86 API 23 emulator and uses a generated WAV file. Run it from the Actions tab for a fresh source build with a temporary CI test key. The release signing key stays outside the repository.

[Signed Android 6 upgrade run](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/49977198204) passed. This earlier test covered internal builds 1 and 2 on API 23. This historical test does not cover the interface in build 4. The script opened the menus, folder and playlist views, favourites and history, selected a track, operated both players and the queue, checked playing state after Home and stopped playback. No fatal Java exception was recorded. This does not reproduce the Lenovo firmware or confirm audible output.

## Device checks still required

1. On a Lenovo K3 Note running Android 6, install and launch twice. Deny access, retry and grant it. Check empty-library behavior.
2. Compare internal and removable storage listings with Android's media index. Test folder isolation, exclusions, search, favourites, history and playlist persistence.
3. Play MP3 and AAC with the screen off for 30 minutes. Test notification buttons, headphone disconnect, temporary focus loss and SD card removal. Confirm pause, resume, sleep timer and stop.
4. Repeat with a large library. Record cold start using adb shell am start -W -n org.grimmoir.luneralite/.Library and PSS using adb shell dumpsys meminfo org.grimmoir.luneralite. Compare idle, playback and post-pause usage.
5. Compare identical playlists, volume, time and battery conditions using Android batterystats. Inspect wake locks after stopping. Repeat on Android 8 and Android 13 or later for notification and permission paths.

No release approval or on-device performance result is implied. Lite uses static panels, a browser link for releases, local tag overrides, local lyrics and full-track ringtones. Audio effects depend on the device.
