# Stable release verification

## 1.1.1 · Build 24

The compact APK is 140,389 bytes. SHA-256 is `928e5e342606bb581a7b2111704fa1e9da31f775c64a5181e44e9871d7c93a19`. Package and release signing identity are unchanged.

[Android 6 verification](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50781596728) includes the signed upgrade from Build 22. Separate disposable builds exercise the updater on Android 6 with local release responses. The version-only test from 24 to 25 installed using a 20,393-byte patch for a 140,381-byte target without fetching the full APK. A corrupted patch triggered full download and installation. Playback succeeded after both updates. Real savings depend on the changes, compression and transfer encoding.

Run `bash scripts/check_patch.sh old.apk new.apk` to verify a reconstructible pair and rejection of a wrong source, truncated payload, incorrect source and target codes, and mismatched target digest. Run the patch and fallback jobs for installer testing.

## 1.1.0 · Build 22

The signed APK is 136,317 bytes and retains the Build 18 certificate, package ID and Android 6 minimum. Its SHA-256 is `d2eaa338ede41782fa200c9359d18bd4fe1a9dd6222a0e817c4680de2f20da38`.

[All 13 verification jobs](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50731138919) passed. The upgrade test installed over 1.0.0 Build 18, acknowledged the new release notes and played the existing library track after restart. Other checks covered both themes, audio, menu selection, queues, covers, photo editing, stress and Gradle builds on the Android 6 emulator.

## 1.0.0 · Build 18

| Property | Value |
| --- | --- |
| Package | `org.grimmoir.luneralite` |
| Minimum / target API | 23 / 36 |
| Signed compact APK | 128,053 bytes |
| APK SHA-256 | `41ddb479274ffbf0732e5a217712facc81b6ebf6ea2d74f7c06daf2b5d9d58d1` |
| Signing certificate SHA-256 | `1852c4a54629160756c218eff3ec3bb316667b8a2f3e4de25943909ec0491dc0` |

The compact APK passed signature verification with v1 and v2 and uses the Build 17 certificate. The SDK compatibility scan, queue tests and lyric tests passed. A local rebuild can have a different digest. Compare the published checksum against the downloaded asset.

[Release verification on GitHub Actions](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50648994190) exercises the signed APK on Android 6 and compiles the Gradle debug and release variants. The device jobs cover playback, navigation, storage permissions, folders, sound, notifications, the lock screen, photo editing and a 96-track stress test.

[Clean JDK 21 rebuild](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50649559556) produced a byte-for-byte match for the signed APK’s classes.dex. Use JDK 21 for comparison. The runner’s default JDK 25 produced different bytecode.

[Source migration test](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50646086711) installed the reorganized Build 17 over the earlier source build with a shared disposable signing key. A favourite survived the replacement and played successfully.

The automated tests use x86 emulators. They do not establish battery life, sound quality or latency on a physical Lenovo K3 Note. See [Building and testing](BUILDING.md) to run them on a fork.
