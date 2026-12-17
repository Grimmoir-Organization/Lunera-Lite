# Lunera Lite 1.0.0

Lunera Lite is an Android 6+ compatibility build of [Lunera 2.1.10.2](https://github.com/Grimmoir-Organization/Lunera/tree/805ddae20f9175be77ec4eb01c6fec369e03e9fe). It uses the same Compose screens and resources. The earlier separate Java layouts are retired. The Android application ID remains `org.grimmoir.luneralite`. This preview uses internal version code 7.

## Upgrading from the earlier Lite preview

Keep your installed app. Export your collections before testing and install the signed APK over the previous version. On the welcome screen, allow music access, choose Music folders, select the folders to scan, then tap Done and Get Started. The library never adds other folders automatically.

Lite attempts to match favourites and playlists by local MediaStore ID during scans. Removable storage, changed IDs and unavailable tracks can prevent matches. The previous wallpaper file and compatible playback switches are reused where possible. Framing, history, manual tags, saved queue, old backup files and per-folder banner settings use different formats. Keep the earlier backup for reference. The two apps have separate private data.

## Android compatibility

- The player uses Lunera’s Media3 service with platform audio decoders. Codec support depends on the phone. Native ONNX model inference and bundled FFmpeg extensions are excluded.
- Before Android 8, Lite uses the legacy audio focus and vibrator APIs and skips notification channels. Before Android 10 it uses the standard lyrics rendering path. Glass is subject to the same hardware and Android checks as Lunera.
- Private preference files replace the 64-bit native key-value library. This keeps the universal build usable on both 32-bit and 64-bit Android systems.
- The app uses local music mode. The shared app manifest includes network and installer access for update features. Automatic update alerts are paused and the repository target is Lunera Lite.
- The shared interface and libraries have a larger footprint than the earlier separate Lite prototype. Device performance and battery life need measurement.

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
