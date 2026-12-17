# Lunera Lite

**1.0.0 · Android 6.0 or later · Offline music player**

Lunera Lite is designed for phones with limited memory, starting with the Lenovo K3 Note. This is a signed test build. Android 6 device validation and battery measurements are still pending.

## Testing 1.0.0

Install over either earlier rebuild to keep local preferences. The public version stays at 1.0.0 until playback is confirmed on the Lenovo K3 Note. Only the internal Android version code increases for test updates. Songs, Folders, Favourites, History and Playlists are available from the bottom navigation. Back returns from a folder or playlist to its parent list. A mini player appears after a song is selected.

Android 6 and 7 receive explicit media button and transport control registration. The player checks queue bounds and handles invalid media states during pause, seek and position reads.

If Lite closes unexpectedly, reopen it and choose **More → Last crash report → Copy**. The app keeps one private Java crash report on the device. It includes the phone model, API level, last recorded action, exception classes and stack frames. The app never uploads the report. Use **Delete** to remove it. Native crashes, process kills and errors before initialization may leave no report.

## Listen

1. Open Lunera Lite and grant access to local music.
2. Tap a song to play it. Tap the mini player for artwork, seeking, shuffle, repeat and the queue.
3. Open **Folders** to play a single folder. Under **More → Folders in All Songs**, clear any folders you want to hide from All Songs. They remain available in Folders.
4. Tap the three dots beside a song or long-press it to change favourites, add it to a playlist or queue, or open its folder. **Find** scrolls to the first matching title or artist.
5. Open **More** to rescan, locate the playing track, manage playlists, set a sleep timer or stop playback.

The library reads music indexed by Android MediaStore. An SD card must be mounted and indexed by Android. Files classified as non-music may be absent. A scan runs when the library activity is created or when requested. History contains the 200 most recently played distinct tracks. The last saved position can be resumed manually.

## Design

The library, folder queues, in-list search, mini player and separate playback service follow [Lunera 2.1.10.2](https://github.com/Grimmoir-Organization/Lunera/tree/v2.1.10.2). The implementation uses Java and Android framework APIs. No external runtime libraries, native binaries, analytics, network access or periodically scheduled work are bundled.

| Component | Responsibility |
| --- | --- |
| Library | Recycled song rows, navigation, playlists and player controls |
| Songs | Off-main-thread MediaStore queries using version-specific columns |
| Playback | One MediaPlayer, media session, audio focus, foreground controls and unplug handling |
| Order | Queue boundaries, repeat and random selection |
| Artwork | On-demand thumbnail loading with a separate API 29 path |

Only the visible player refreshes progress, every 1.5 seconds during playback. The player manages the playback wake lock. Ordinary pause drops foreground status and schedules resource release after one minute. Artwork uses a sampled legacy album image or a system thumbnail. The library retains track metadata in memory. Battery use and memory consumption depend on the device and library size.

## Build and test

Use Linux, Bash, OpenJDK 21, zip, Python 3, Android SDK Platform 36 and Build Tools 36.0.0. Set ANDROID_HOME to the SDK directory.

```sh
bash build.sh
python3 tests/check.py
javac -d build src/org/grimmoir/luneralite/Order.java tests/OrderTest.java
java -ea -cp build org.grimmoir.luneralite.OrderTest
```

The unsigned output is build/unsigned.apk. To sign, set LITE_STORE and LITE_PASS_FILE to private absolute paths outside the repository, then run the build again. The signer expects a single-key keystore. Never commit credentials.

- Package ID `org.grimmoir.luneralite`
- Version code 3
- Minimum API 23, target API 36
- Signing certificate SHA-256 `1852c4a54629160756c218eff3ec3bb316667b8a2f3e4de25943909ec0491dc0`

See [Validation](VALIDATION.md) for test coverage and the device checklist. Licensed under [GPL v3](LICENSE).
