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
99200fcc568cd0d5bd616171cf461f638c464221a6af6a0818064374ebb77ae9
```

Build Tools verified ZIP alignment and v1 signing for API 23, plus v2 and v3 for newer Android versions.

## Android 6 emulator

Build 4 covers the redesigned library, artwork, focus, player controls, settings and local image editor. [Signed build 4 test](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/49981962124) exercises an upgrade from build 3, a generated WAV track, both player surfaces, background state, and the Android document picker. The image fixture is an emulator screenshot. A separate run from main builds the source with a temporary test key.

The GitHub Actions workflow boots a stock x86 API 23 emulator and uses a generated WAV file. Run it from the Actions tab for a fresh source build with a temporary CI test key. The release signing key stays outside the repository.

[Signed Android 6 upgrade run](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/49977198204) passed. This earlier test covered internal builds 1 and 2 on API 23. This historical test does not cover the interface in build 4. The script opened the menus, folder and playlist views, favourites and history, selected a track, operated both players and the queue, checked playing state after Home and stopped playback. No fatal Java exception was recorded. This does not reproduce the Lenovo firmware or confirm audible output.

## Device checks still required

1. On a Lenovo K3 Note running Android 6, install and launch twice. Deny access, retry and grant it. Check empty-library behavior.
2. Compare internal and removable storage listings with Android's media index. Test folder isolation, exclusions, search, favourites, history and playlist persistence.
3. Play MP3 and AAC with the screen off for 30 minutes. Test notification buttons, headphone disconnect, temporary focus loss and SD card removal. Confirm pause, resume, sleep timer and stop.
4. Repeat with a large library. Record cold start using adb shell am start -W -n org.grimmoir.luneralite/.Library and PSS using adb shell dumpsys meminfo org.grimmoir.luneralite. Compare idle, playback and post-pause usage.
5. Compare identical playlists, volume, time and battery conditions using Android batterystats. Inspect wake locks after stopping. Repeat on Android 8 and Android 13 or later for notification and permission paths.

No release approval or on-device performance result is implied. Lyrics, backup/restore, automatic updates, advanced effects and full UI parity are outside this test build.
