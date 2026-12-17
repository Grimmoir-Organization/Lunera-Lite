# Lunera Lite

**1.0.0 · Android 6.0 or later · Offline music player**

Lunera Lite is designed for phones with limited memory, starting with the Lenovo K3 Note. This is a signed test build. Android 6 device validation and battery measurements are still pending.

## Testing 1.0.0

Install this APK over the earlier rebuild to keep local preferences. The public version stays at 1.0.0. All songs, Playlists, Folders and History are available from the bottom navigation. Open Playlists to reach Favourites. Back returns from a folder or playlist to its parent list. A mini player appears after a song is selected.

Android 6 and 7 receive explicit media button and transport control registration. The player checks queue bounds and handles invalid media states during pause, seek and position reads.

If Lite closes unexpectedly, reopen it and choose **Settings → About Lunera → Last crash report → Copy**. The app keeps one private Java crash report on the device. It includes the phone model, API level, last recorded action, exception classes and stack frames. The app never uploads the report. Use **Delete** to remove it. Native crashes, process kills and errors before initialization may leave no report.

## Listen

1. Open Lunera Lite and grant access to local music.
2. Tap a song to play it. Tap the mini player for artwork, seeking, shuffle, repeat and the queue.
3. Open **Folders** to play a single folder. Under **Settings → Library → Folders in All Songs**, clear any folders you want to hide from All Songs. They remain available in Folders.
4. Tap the three dots beside a song or long-press it to change favourites, add it to a playlist or queue, or share the file. **Find** highlights matches in place. Tap the down arrow to cycle through results.
5. Use the floating crosshair above Shuffle to focus the current or last played song. Focus stays in the current list when possible. For excluded songs it opens the containing folder. The crosshair inside the player returns to the library.
6. Use the gear to open **Settings** for rescanning, sleep timer, playback and diagnostics.

## Player and sound

The three dots on a library row open song information, queue, playlist, tag and file actions. The three dots next to the heart in Now Playing open Play speed & pitch, Set as ringtone, Edit tags, Move to a folder and Delete song. Tag changes live in Lite. Ringtones use the full track and require Android system settings access. Moving and deleting affect real files after confirmation and can require storage write access. Android may deny changes on protected storage.

The volume slider adjusts media volume. Below it are Sleep timer, Details, Repeat and Equalizer. The bottom row opens lyrics, output and queue. Speed, pitch and equalizer support depend on the decoder and audio driver. Import LRC or TXT in Lyrics. Timed lines are highlighted and scroll during playback. Manual scrolling suspends automatic scrolling briefly. Settings → Player & audio includes playback preferences and a stop-after-each-song option.

Search Settings from the bottom of the screen. Software Update opens the releases page through your browser on request. Backup & restore saves local collections, excluding audio files. Listening statistics stay on the phone.

### Collections and playback preferences

Open a folder, playlist or Favourites and tap the pencil on its banner. Choose Berry, Indigo, Teal, Plum or Copper, select a local photo, or restore the automatic artwork. The photo is saved privately and cropped to fill the banner. Banner images are excluded from collection backups.

**Settings → Player & audio → Playback controls** can restore queue order, shuffle and repeat, pause when muted, and keep the screen on while playing. Saved queue entries refer to local MediaStore IDs. Missing tracks are skipped. Open Queue to see artwork, track lengths and the current track. Tap another track to jump to it.

## Appearance

Choose **Settings → Appearance → Custom image background**. Pick a local image and drag it to frame the crop. Rotate, adjust zoom, dimming or blur, then tap **Apply**. The library, settings and player share this background. Return to Appearance to edit the saved crop, reset it or switch light and dark themes.

Lite saves a downsampled private copy. The source photo is left intact. Static artwork, translucent surfaces and a bounded thumbnail cache keep decorative animation and live blur out of playback.

The library reads music indexed by Android MediaStore. An SD card must be mounted and indexed by Android. Files classified as non-music may be absent. A scan runs when the library activity is created or when requested. History contains the 200 most recently played distinct tracks. The last saved position can be resumed manually.

## Design

The library, folder queues, in-list search, mini player and separate playback service follow [Lunera 2.1.10.2](https://github.com/Grimmoir-Organization/Lunera/tree/v2.1.10.2). The implementation uses Java and Android framework APIs. No external runtime libraries, native binaries, remote analytics, network access or periodically scheduled work are bundled.

| Component | Responsibility |
| --- | --- |
| Library | Recycled song rows, navigation, playlists and player controls |
| Songs | Off-main-thread MediaStore queries using version-specific columns |
| Playback | One MediaPlayer, media session, audio focus, foreground controls and unplug handling |
| Order | Queue boundaries, repeat and random selection |
| Artwork | On-demand artwork and cached row thumbnails with a separate API 29 path |

Only the visible player refreshes progress, every 1.5 seconds during playback. The player manages the playback wake lock. Ordinary pause drops foreground status and schedules resource release after one minute. Artwork uses a sampled legacy album image or a system thumbnail. The library retains track metadata in memory. Battery use and memory consumption depend on the device and library size.

## Build and test

Use Linux, Bash, OpenJDK 21, zip, Python 3, Android SDK Platform 36 and Build Tools 36.0.0. Set ANDROID_HOME to the SDK directory.

```sh
bash build.sh
python3 tests/check.py
javac -d build src/org/grimmoir/luneralite/Order.java tests/OrderTest.java
java -ea -cp build org.grimmoir.luneralite.OrderTest
javac -d build src/org/grimmoir/luneralite/LyricLines.java tests/LyricLinesTest.java
java -ea -cp build org.grimmoir.luneralite.LyricLinesTest
```

The unsigned output is build/unsigned.apk. To sign, set LITE_STORE and LITE_PASS_FILE to private absolute paths outside the repository, then run the build again. The signer expects a single-key keystore. Never commit credentials.

- Package ID `org.grimmoir.luneralite`
- Version code 6
- Minimum API 23, target API 36
- Signing certificate SHA-256 `1852c4a54629160756c218eff3ec3bb316667b8a2f3e4de25943909ec0491dc0`

See [Validation](VALIDATION.md) for test coverage and the device checklist. Licensed under [GPL v3](LICENSE).
