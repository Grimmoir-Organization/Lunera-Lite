# Lunera Lite 1.0.1 — verification status

**Status: release candidate; not yet approved as a final stable release.**

## Build identity

- Application ID: `org.grimmoir.lunera.lite`
- Version: `1.0.1` / version code `10001`
- Minimum Android: `6.0` (API 23)
- Target SDK: `36`; compile SDK: `37`
- Release APK size: 63,563,019 bytes
- APK SHA-256: `d57ce18097e8c4a77eb6d91681f671500cfedeb0f4ffed4bfd4ee91f52a8b551`

## Completed checks

- Optimized release APK and release test APK were produced from the 1.0.1 source checkpoint.
- Release unit tests: **370 passed, 0 failures, 0 errors, 0 skipped**.
- APK ZIP integrity check passed.
- APK Signature Scheme v1 and v2 verification passed.
- Signing certificate SHA-256 matches the existing Lite 1.0.0 release certificate: `583e9802ac8f8a46ea8c37512ba28a43350cddcaa72dba416daac02f20c509b8`.
- Application ID, version and minimum SDK were checked against the build configuration.

## Still pending before a stable GitHub release

- Final APK end-to-end integration checks on Android emulators/devices have not been completed for this 1.0.1 candidate. The 1.0.0 integration results must not be presented as 1.0.1 results.
- Physical ARM phone acceptance, real Bluetooth/wired headset tests, manufacturer background restrictions, battery drain and thermal behaviour remain unverified.
- Not every packaged native library has 16 KB ELF load alignment. In particular, the `libmmkv.so` copies for `armeabi-v7a` and `x86` report 4 KB load alignment. Do not claim full 16 KB page-size alignment support for this build.

Do not mark this candidate as the latest stable release or claim that final device integration passed until the pending checks are completed and the report is updated.
