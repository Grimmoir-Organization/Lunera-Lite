<div align="center">
<img src="assets/branding/lunera-logo.svg" width="112" height="112" alt="Lunera Lite logo">

# Lunera Lite

**Your local music, with Lunera's familiar interface.**

Android 6.0+ · Local playback · GPL-3.0

[Download APK](https://github.com/Grimmoir-Organization/Lunera-Lite/releases) · [Regular Lunera](https://github.com/Grimmoir-Organization/Lunera) · [Report an issue](https://github.com/Grimmoir-Organization/Lunera-Lite/issues)

A [Grimmoir Organization](https://github.com/Grimmoir-Organization) project.
</div>

## Version 1.0.1

Restores the original Lunera 1.8.3 interface for the selected Lite features. The original song rows, bottom navigation, floating mini-player, full player, lyrics, queue, folders, playlists and grouped settings are retained. Decorative motion is disabled.

This 1.0.1 build is a release candidate, not yet a final stable release. 370 release unit tests passed; final APK integration/device validation remains pending. See [verification status](WORK_STATUS.md) and the [test report](docs/RELEASE-TEST-RESULTS.md).

## Screenshots

<table><tr><th>Library</th><th>Player</th><th>Settings</th></tr><tr>
<td><img src="assets/screenshots/lite-library.png" width="240" alt="Lunera Lite library"></td>
<td><img src="assets/screenshots/lite-player.png" width="240" alt="Lunera Lite player"></td>
<td><img src="assets/screenshots/lite-settings.png" width="240" alt="Lunera Lite settings"></td>
</tr></table>

## Selected features

- All songs, folders and subfolders, search, sorting, favourites, and editable playlists.
- Focus the playing or last-played song; exclude folders and short audio; manual library rescan.
- Play/pause, seek, previous/next, queue add/remove/reorder, shuffle and repeat.
- Remember the last song, playback position and queue.
- Background playback, notification/lock-screen controls, headset and Bluetooth media commands, headphone-disconnect pause.
- Sleep timer: stop at the deadline, or finish the song playing when the deadline expires. Turn off appears only while a timer is active.
- Embedded lyrics, local LRC/TXT import, synchronized display, lyric and timing editing.
- Embedded album artwork and manually selected local artwork.
- Light/dark/system themes, accent colours and static custom background images.
- Manual in-app update checking against this repository's stable releases.

Playback speed, pitch, EQ, crossfade, online music/lyrics/artwork discovery, animated backgrounds and decorative launch/icon/page animations are excluded or disabled in Lite. No periodic library scan or update worker is scheduled. Shared inherited source remains where needed to build the original interface; its presence does not expose additional online product features.

## Playback lifecycle

Switching apps or turning off the screen keeps music playing. Removing Lite from Recents stops playback, clears the timer and removes the foreground notification. Lite does not add a notification X button. Reopening remains usable and does not automatically restart stopped music.

## Installation

Download **Lunera-Lite-1.0.1.apk** from [Releases](https://github.com/Grimmoir-Organization/Lunera-Lite/releases). Android 6.0 / API 23 or newer is required. Grant audio permission and select music folders.

Package: `org.grimmoir.lunera.lite`. Version: `1.0.1` / `10001`. It is separate from regular Lunera. Keep the installed Lite app when updating so its private data survives. Migration covers 1.0.0 music folders, favourites, playlists, imported lyrics, queue, position, theme/accent and custom background.

## Build

Use JDK 21, the included Gradle wrapper, SDK Platform 37.0 / Build Tools 37.0.0, and Platform 36 / Build Tools 36.0.0 for shared modules. Set `sdk.dir` in an untracked `local.properties`.

```sh
./gradlew :app:assembleUniversalFossDebug
./gradlew :app:testUniversalFossDebugUnitTest
```

For a signed release, keep the keystore at `app/keystore/release.keystore` and provide `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` through the environment:

```sh
./gradlew :app:assembleUniversalFossRelease
```

Do not commit signing material. Debug builds use a `.debug` package suffix and cannot update an installed release.

The source ZIP includes the required Kotlin modules, Android resources, Gradle wrapper, database schemas, tests, licenses and documentation. SDKs, build outputs, caches, APKs, local configuration and signing secrets are excluded. The original interface needs its corresponding multi-module code and resources.

## Release publishing

See [docs/PUBLISHING.md](docs/PUBLISHING.md). Use tag `v1.0.1`, attach the signed APK, matching project ZIP, test report, checksums and `changelog.json`. GitHub also generates source archives from the tagged commit.

## License and credits

GNU General Public License v3.0. See [LICENSE](LICENSE), [NOTICE](NOTICE), [UPSTREAM_NOTICE](UPSTREAM_NOTICE), and module-specific notices. Based on [Convx](https://github.com/cosmictaserdev-creator/Convx) and regular Lunera. Original attribution is preserved.
