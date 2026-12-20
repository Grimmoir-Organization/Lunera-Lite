# Changelog

## 1.0.0 Stable · Build 18 · 20 December 2026

First stable release of the restructured Lunera Lite project for Android 6.0 and later.

### For listeners

- Play local music by folder, playlist, favourite or listening history. Use search and Focus to find tracks.
- Control playback from Now playing, the lock screen or notifications. Set a sleep timer and adjust sound with the device equalizer.
- Customize backgrounds and banners, view weekly listening activity and back up library data.
- Check for signed releases from Software Update. Existing Build 17 users can update in place.

### For developers

- Open the project in Android Studio or compile a compact APK with the SDK-only build script.
- Install debug alongside stable. Set the application ID and version in gradle.properties and the GitHub repository in ReleaseConfig.java.
- Use the feature controllers, source map, standalone Java tests and Android 6 emulator workflow to make and verify changes.
- Crash reports now use the configured version and build number.

The player interface and playback controls carry over from Build 17. This release updates the project structure and in-app release notes.
