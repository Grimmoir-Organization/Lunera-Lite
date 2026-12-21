# Changelog

## 1.1.0 Stable · Build 22 · 21 December 2026

Android 6.0+ · Build 22

Install over your current Lite installation to keep your library, playlists and settings. In Lite, open **Settings → Software Update → Check for updates**.

### Listening Insights

See listening time for today, the past seven days or all time. Tap a day to see its total. Browse recent songs, folders and artists, or share a listening summary.

### Crimson design

A new crescent logo, compact song rows and initials for missing artwork make the library easier to scan. Tap the page title to search.

### Quick menus

Open the sliders to sort by name, artist, date added or play time. Tap Descending to reverse the order. Song actions, playlists, queues and folder choices now open in floating menus.

### Bug fixes

Date added now uses the Android media library’s added date instead of the track ID. Lite remembers the sort direction for each tab. Rounded menus have clearer edges in light mode.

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
