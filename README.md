# Lunera Lite

An offline music player for Android 6.0 and later. Lite uses Android Views and MediaPlayer. Songs and listening history stay on the device. GitHub provides release checks and downloads.

[Install the published APK](https://github.com/Grimmoir-Organization/Lunera-Lite/releases/latest/download/Lunera-Lite-1.0.0.apk) · [Using Lite](docs/USAGE.md) · [Build and test](docs/BUILDING.md) · [Forking](docs/FORKING.md)

## Run a development copy

Open the repository root in Android Studio. Use JDK 21 and install Android SDK Platform 36 and Build Tools 36.0.0. Select the **app** configuration and run **debug**. The debug application ID ends in `.debug`, so it keeps a separate library from the installed player.

From a terminal, run `./gradlew :app:assembleDebug` or `gradlew.bat :app:assembleDebug` on Windows. For the small release APK, use [the SDK-only build](docs/BUILDING.md#compact-apk). Both use the same Java files, manifest and resources.

## Find the code

| I want to change | Start here |
| --- | --- |
| Library, search or music folders | [Library](app/src/main/java/org/grimmoir/luneralite/Library.java), [LibrarySearch](app/src/main/java/org/grimmoir/luneralite/LibrarySearch.java), [MusicFolders](app/src/main/java/org/grimmoir/luneralite/MusicFolders.java) |
| Now playing, queue or sleep timer | [PlayerScreen](app/src/main/java/org/grimmoir/luneralite/PlayerScreen.java) |
| Playback service and playback order | [Playback](app/src/main/java/org/grimmoir/luneralite/Playback.java), [Order](app/src/main/java/org/grimmoir/luneralite/playback/Order.java) |
| Equalizer and audio output | [TonePanel](app/src/main/java/org/grimmoir/luneralite/TonePanel.java), [Devices](app/src/main/java/org/grimmoir/luneralite/Devices.java) |
| Settings and analytics | [SettingsScreen](app/src/main/java/org/grimmoir/luneralite/SettingsScreen.java), [Insights](app/src/main/java/org/grimmoir/luneralite/Insights.java) |
| GitHub releases | [ReleaseConfig](app/src/main/java/org/grimmoir/luneralite/ReleaseConfig.java), [Update guide](docs/UPDATES.md) |

See the [architecture guide](docs/ARCHITECTURE.md) for the remaining features and data flow.

## Contribute

Read [CONTRIBUTING.md](CONTRIBUTING.md), [test results](docs/VALIDATION.md), [changes](CHANGELOG.md) and the [security policy](SECURITY.md). The project is licensed under [GNU GPL v3](LICENSE).
