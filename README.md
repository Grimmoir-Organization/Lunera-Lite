# Lunera Lite

**1.1.1 Stable** · Build 24 · Android 6.0+ · 140 KB

Lunera Lite plays music stored on your phone. It opens directly to your library and uses native Android controls for playback. Songs, playlists and listening history stay on your device. The app connects to GitHub for software updates.

[Download the signed APK](https://github.com/Grimmoir-Organization/Lunera-Lite/releases/latest/download/Lunera-Lite-1.1.1.apk) · [Release notes](CHANGELOG.md) · [Checksums](https://github.com/Grimmoir-Organization/Lunera-Lite/releases/download/v1.1.1-build.24/SHA256SUMS.txt)

**Updating from 1.1.0?** Install this full APK once. From Build 24, Lite uses a smaller matching patch when available and falls back to the full download if needed. See [publishing patches](docs/UPDATES.md#patch-releases-from-build-24).

## Screenshots

| All songs | Now playing | Settings |
| :---: | :---: | :---: |
| [![Song library with cover art and the mini player](docs/screenshots/all-songs.webp)](docs/screenshots/all-songs.webp) | [![Album art, playback controls, sleep timer and equalizer](docs/screenshots/now-playing.webp)](docs/screenshots/now-playing.webp) | [![Settings with software updates, backups and appearance options](docs/screenshots/settings.webp)](docs/screenshots/settings.webp) |

These screenshots show Lite with a custom background. In 1.1.1, **Listening & app usage** is called **Listening Insights**.

## Start listening

1. Install the APK and allow access to local audio. If you already use Lite, open **Settings → Software Update → Check for updates** and install over your current copy. Keep the app installed to preserve your data.
2. Select the folders you want and tap **Apply**. Use **Folders in All Songs** to choose which folders appear in the combined list.
3. Tap a track, then open the mini player. Use **Focus** to return to the playing track in your library.

| Feature | What you can do |
| --- | --- |
| Library | Tap the library title to search, sort by date added, browse folders, manage playlists, mark favourites and revisit history |
| Now playing | Manage the queue, read available lyrics, set a sleep timer and use notification or lock-screen controls |
| Sound | Change volume, adjust speed and pitch, select an EQ preset or reset all bands |
| Personalization | Choose a theme, edit background images and customize collection banners |
| Listening Insights | Compare daily listening, check lifetime totals and explore recent songs, artists and folders |

Audio effects and output routing depend on the device. See the [user guide](docs/USAGE.md) for details.

## Build a development copy

Open the repository root in Android Studio with JDK 21, Android SDK Platform 36 and Build Tools 36.0.0. Select **app → debug** or run the wrapper from the repository root.

```sh
./gradlew :app:assembleDebug
```

On Windows use `gradlew.bat :app:assembleDebug`. The debug app has a separate application ID and data directory. You can install it alongside stable Lite without the release key.

For the compact APK, set `ANDROID_HOME` and run `bash build.sh` on Linux. Both paths compile the same Java source and resources. See [building and testing](docs/BUILDING.md).

## Find your way around the repository

| Path | Contents |
| --- | --- |
| [app/src/main/java](app/src/main/java/org/grimmoir/luneralite) | Android entry points, feature controllers, data, playback, analytics, lyrics and UI components |
| [app/src/main/res](app/src/main/res) | Notification layouts, artwork and icons |
| [app/src/test](app/src/test) | Queue and lyric parsing tests |
| [scripts](scripts) | APK compatibility checks, standalone tests and emulator automation |
| [.github/workflows](.github/workflows) | Android 6 and Gradle verification |
| [gradle.properties](gradle.properties) | Application ID, version and build number |
| [docs](docs/README.md) | Architecture, build, signing, update and verification guides |

**Creating a fork?** Start with [Forking Lite](docs/FORKING.md). Give your build a distinct application ID, configure [ReleaseConfig.java](app/src/main/java/org/grimmoir/luneralite/ReleaseConfig.java) for your own GitHub repository and use your own signing key.

[Architecture](docs/ARCHITECTURE.md) · [Test results](docs/VALIDATION.md) · [Contributing](CONTRIBUTING.md) · [Security](SECURITY.md) · [GNU GPL v3](LICENSE)
