# Lunera Lite 1.0.0

Lunera Lite is an Android 6+ compatibility build of [Lunera 2.1.10.3](https://github.com/Grimmoir-Organization/Lunera/tree/0b0945efb1b36f261752efa123239ebd96418c1c). It uses the same Compose screens and resources. The earlier separate Java layouts are retired. The Android application ID remains `org.grimmoir.luneralite`. Build 11 uses a compact layout and a flat player background.

## Updating Lite

On builds 8 through 10, open Settings → Software Update and tap Check for updates. If using build 7, install this signed APK manually once. Build 7 does not discover higher builds of the same version. Do not uninstall or clear app data.

Settings → Software Update includes manual checks, automatic checks, notifications and a pre-release switch. New installs check stable releases by default. Lite checks [its own GitHub releases](https://github.com/Grimmoir-Organization/Lunera-Lite/releases) every six hours when connected. Android may defer scheduled checks to conserve battery. Later snoozes the current offer for 24 hours. Music playback works offline.

Tags such as `v1.0.0-build.11` compare by version first, then by numeric Android build code. Attach a universal `Lunera-Lite-*.apk` and optionally `changelog.json`. Lite checks the package, signing certificate, increasing version code and matching release identity before handing the APK to Android for installation.

## Moving from build 6 or earlier

Keep your installed app. Export your collections before testing and install the signed APK over the previous version. On the welcome screen, allow music access, choose Music folders, select the folders to scan, then tap Done and Get Started. The library never adds other folders automatically.

Lite attempts to match favourites and playlists by local MediaStore ID during scans. Removable storage, changed IDs and unavailable tracks can prevent matches. The previous wallpaper file and compatible playback switches are reused where possible. Framing, history, manual tags, saved queue, old backup files and per-folder banner settings use different formats. Keep the earlier backup for reference. The two apps have separate private data.

## Android compatibility

- The player uses Lunera’s Media3 service with platform audio decoders. Codec support depends on the phone. Native ONNX model inference and bundled FFmpeg extensions are excluded.
- Before Android 8, Lite uses the legacy audio focus and vibrator APIs and skips notification channels. Before Android 10 it uses the standard lyrics rendering path. Lite uses static surfaces and disables glass rendering.
- Private preference files replace the 64-bit native key-value library. This keeps the universal build usable on both 32-bit and 64-bit Android systems.
- The app uses local music mode. The shared app manifest includes network and installer access for update features. Automatic checks target Lunera Lite.
- The shared interface and libraries have a larger footprint than the earlier separate Lite prototype. Device performance and battery life need measurement.

## Changes for low-memory devices

- The scanner reads a compact database projection, indexes folders during the same MediaStore pass and groups up to 48 writes per transaction. It checks the lyrics database only after finding a local lyric file.
- The default slim seek bar and elapsed time read progress while drawing. Custom seek handles still use the original slider. Album art is decoded on demand and notification art uses a separate size limit.
- The JavaScript engine used by online stream modules is excluded. The local player keeps the Lunera Compose screens, Media3, widgets and GitHub updater.

- The library listens for audio changes. Opening the app can refresh the library after 15 minutes. Changes to unrelated files no longer trigger a scan. A scan already in progress may finish after Home is pressed. A new scan requested while the app is hidden waits for its return.
- A paused, unbound player becomes eligible for shutdown after one minute. Background playback continues while playing. The local playback buffer targets 4 to 10 seconds. The audio chain skips BPM analysis, streaming stall detection and automatic DJ processing.
- Lite omits tab and screen transitions, list stretch, press bounce, album and icon transitions, and scrolling titles. The full player leaves composition when collapsed. Custom home photos are decoded at a target of 540 × 960 without a blur pass. Android 6–7 and low-RAM devices cap the image cache at 4.5% of the heap or 6 MiB, whichever is smaller. Other devices use up to 8% or 16 MiB.

## Lower rendering overhead

Lite skips the animated logo and uses theme or solid player backgrounds and static playing indicators. The Compose motion policy applies only to this app. Progress updates are less frequent and artwork has a smaller cache budget. Choose a still image under Settings → Appearance → Themes & colors. Animated GIF and video backgrounds are disabled. Existing video files are left alone.

Japanese titles and original lyric lines still display. The optional Kuromoji dictionary for converting Japanese lyrics into Latin characters is excluded.

## Build

Use Linux with Git, JDK 21, Android SDK platforms 36 and 37, Build Tools 36.0.0 and 37.0.0, and ANDROID_HOME configured. The first build requires network access.

```sh
bash prepare.sh
bash build.sh
```

The preparation script verifies the pinned Git tree and applies `lite.patch` under `build/source`. Move that folder before preparing a different revision. To inspect the exact changes, see the patch. The unsigned APK is under `build/source/app/build/outputs/apk/universalFoss/release/`. For local signing set LITE_STORE and LITE_PASS_FILE to private paths outside the repository. Never commit signing files.

CI uses a disposable test key and a generated silent WAV. It exercises onboarding, the Android media scanner, folder selection and playback on an API 23 emulator. An emulator cannot validate a Lenovo audio driver or physical audio output.

The pinned source includes the full GPL license, NOTICE, UPSTREAM_NOTICE and contributors. Changes in this repository are distributed under the same GPL terms.

See [validation results](VALIDATION.md) for the emulator runs and the signed APK checksum.
