# Lunera Lite 1.0.1 — build verification report

Date: 10 November 2026 (India time)

## Artifact

| Item | Result |
|---|---|
| Package | `org.grimmoir.lunera.lite` |
| Version | `1.0.1` / version code `10001` |
| Minimum Android | Android 6.0 / API 23 |
| Target / compile SDK | 36 / 37 |
| APK size | 63,563,019 bytes |
| APK SHA-256 | `d57ce18097e8c4a77eb6d91681f671500cfedeb0f4ffed4bfd4ee91f52a8b551` |
| Signing | APK Signature Scheme v1 and v2 verified |
| Certificate SHA-256 | `583e9802ac8f8a46ea8c37512ba28a43350cddcaa72dba416daac02f20c509b8` |
| Unit tests | 370 passed; 0 failures; 0 errors; 0 skipped |
| APK ZIP integrity | Passed |

The signing certificate fingerprint matches the certificate used for the published 1.0.0 Lite APK, so the candidate retains the same app signing identity. Signing credentials are not included in this repository or source archive.

## Pending validation

The final 1.0.1 APK has **not** completed end-to-end emulator/device integration checks. Previous 1.0.0 emulator results do not validate this 1.0.1 APK. No physical ARM phone acceptance, real Bluetooth/headset accessory test, OEM background-policy test, battery-drain measurement or thermal test is claimed.

The current APK also does not have complete 16 KB native ELF load alignment: `libmmkv.so` for `armeabi-v7a` and `x86` reports 4 KB load alignment. Do not advertise 16 KB page-size support for this candidate.

## Release decision

This report documents a **verification candidate**, not a completed stable release. Keep the GitHub `v1.0.1` release as a draft or prerelease until the pending checks pass, then update this report and the release notes before marking it Latest.
