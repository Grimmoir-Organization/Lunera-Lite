# Lunera Lite 1.0.1 — GitHub publishing checklist

Repository: https://github.com/Grimmoir-Organization/Lunera-Lite

## Update the repository

1. Preserve the existing Git history and the `v1.0.0` release/tag.
2. Replace the tracked project files on `main` with the contents of the matching 1.0.1 source project. Do not nest the project under an extra `Lunera-Lite-1.0.1/` folder in the repository root.
3. Keep `local.properties`, `app/keystore/`, and all signing passwords/keys local. They must never be committed.
4. Commit and push the source before creating a `v1.0.1` tag. The tag must point to the source commit used for the APK.

## Before publishing

The 1.0.1 APK is currently a verification candidate. Final APK integration/device checks remain pending; see `WORK_STATUS.md` and `docs/RELEASE-TEST-RESULTS.md`. Do not mark it Latest or publish it as a stable release until those checks are complete and the reports are updated.

## Release settings after verification

- Tag: `v1.0.1`
- Title: `Lunera Lite 1.0.1 — Original Lunera interface`
- Target: the `main` commit containing the exact 1.0.1 source
- Release type: normal release (not prerelease) only after the pending checks pass
- Attach: `Lunera-Lite-1.0.1.apk`, the matching source ZIP, `RELEASE-TEST-RESULTS.md`, `SHA256SUMS.txt`, and `changelog.json`

GitHub automatically generates Source code (zip) and Source code (tar.gz) from the tag. Keep the separately attached application source ZIP because it is the reproducible project handoff, not merely the GitHub generated repository archive.

## Never upload

- Signing keystores, signing passwords, `local.properties`, SDK folders, Gradle caches or build output.
- The Android instrumentation APK, temporary emulator harnesses or internal restoration scripts.
- The verification checkpoint ZIP as a release asset.

## Repository About text

A local Android music player with Lunera's familiar interface, local lyrics, playlists and static custom backgrounds. Android 6.0+.

Suggested topics: `android`, `kotlin`, `jetpack-compose`, `music-player`, `local-music`, `offline-music`, `lyrics`, `playlists`, `android-6`, `gpl-3-0`.
