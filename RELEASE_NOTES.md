# Lunera Lite 1.0.1 — Original Lunera interface

> **Draft release notes.** The 1.0.1 APK is still a verification candidate. Do not publish it as the latest stable release until the pending device/integration checks in `docs/RELEASE-TEST-RESULTS.md` are complete.

## What's included

- Restore Lunera's familiar library, navigation, mini-player, full player, queue, lyrics, folders, playlists and grouped settings interface.
- Keep static custom backgrounds and theme colours while disabling decorative motion.
- Retain local music library, favourites, playlists, queue, playback position, lyrics and artwork features selected for Lite.
- Continue playback when switching apps or turning off the screen.
- Stop playback, clear the timer and remove the notification when Lite is removed from Recents.
- Keep the Lite package separate from regular Lunera: `org.grimmoir.lunera.lite`.
- Android 6.0+ (API 23); version `1.0.1`, version code `10001`.

## Not included

- Playback speed or pitch controls.
- An app-provided notification X/close button.
- Decorative launch, page, icon or artwork animations.
- Scheduled library scans or background update polling.
- Online lyrics or online artwork fetching.

## Upgrade

Install over the existing Lunera Lite 1.0.0 app. Keep the current app installed while updating so Android can preserve app data. The update uses the same signing certificate as 1.0.0.

## Verification status

- Release unit tests: 370 passed, 0 failures, 0 errors, 0 skipped.
- APK signature v1/v2 and ZIP integrity: verified.
- Final 1.0.1 APK integration/device validation: pending.
- Physical ARM, real Bluetooth/headset, battery and thermal tests: not yet performed.
- Full 16 KB native library alignment: not achieved for all packaged ABIs; `libmmkv.so` for `armeabi-v7a` and `x86` reports 4 KB load alignment.

See `docs/RELEASE-TEST-RESULTS.md`. Update these notes after final checks; only then publish as a normal non-prerelease release and mark it Latest.
