# Source reorganization verification

[Android 6 test run](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50646086711) · [Build 17 baseline source](https://github.com/Grimmoir-Organization/Lunera-Lite/tree/5e2bc0f6acf98ca607aa2582a87d0d8cd0f940ab)

- Android Studio build path via the Gradle wrapper on Linux with JDK 21. Both variants compiled. The debug activity launched on API 23.
- The SDK-only build passed the APK checks. In the same CI job, the signed baseline measured 119,853 bytes and the restructured APK measured 128,045 bytes. These are test signatures. The original GitHub release is unchanged.
- The continuity job built both source trees, signed them with one disposable key, saved a favourite on the baseline and used ADB to install the new build over it. The track remained in Favourites and playback entered the playing state. This tests local replacement without exercising the production signing key or publishing an update.
- The compiled resource table, layouts and drawables matched the original compact build byte for byte. The compiled manifest used fully qualified component names. Normalized component names, SDK levels and permissions matched the baseline. DEX changed.
- Compared with [earlier Build 17 captures](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50615612581), Settings, Software Update, What’s New, About and listening activity matched below the system status bar. The initial EQ image differed in a two-pixel-high strip near the preset row.
- These emulator results do not establish physical Lenovo latency, battery consumption or sound quality.

# Lunera Lite 1.0.0 build 17

119,861 bytes. SHA-256 `dc7a9b835685312fda0a73cd73b3968c399c7cbd8bf0249299cc32c9330c8745`. V1 and V2 signatures verified with the build 16 certificate. APK screening, queue and lyric tests passed.

- [Android 6 emulator matrix](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50615612581) exercised a paused seek from 0:01 to 3:05 on a four-minute fixture, volume, device customization, timer and the weekly activity page. A disposable lower-code build of the same alert logic detected the live build 16 release, posted notification 812, showed the prompt and respected Later across restart. Manual checking still offered the update.
- [Equalizer retest](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50616025481) changed the 60 Hz slider to +5.5 dB and confirmed the reset curve and disabled state. The separate playing seek test could not capture an idle UI during progress updates.
- [Paused controls retest](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50616359522) passed. An edge drag changed the displayed position to 2:39 of 4:00.
- No physical Lenovo performance measurements or long-duration background scheduling tests.

# Lunera Lite 1.0.0 build 16

APK size 115,765 bytes. SHA-256 `8b880e3ab216f93ac42fa00f3e21d8e49d446de66b2b24075f38e7a4bb62f15f`. Same signing certificate as build 15. Static APK and SDK screening, queue and lyric tests passed.

- The Android 6 controls job in [the first run](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50604507270) exercised the centered device panel, volume change, quality selection, icon editor and sleep timer. The separate notification capture stalled at screen sleep.
- [Notification retest](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50605978842) checked the expanded shade, fallback moon, playback state changes, Next and opening Now playing. An MP3 fixture with embedded test art rendered the cover. The initial screen wake returned to the library on the unlocked emulator.
- [Lock screen check](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50606286275) enabled Swipe on a disposable Android 6 emulator. The compact notification showed the moon, track text and transport controls.
- Hardware routing, OEM lock screens and physical Bluetooth accessories are outside these emulator tests. The notification uses platform media controls on Android 12 and later.

# Lunera Lite 1.0.0 build 15

Signed APK size 106,990 bytes. SHA-256 `28e020cfdf15cc8551c9a356133fd72d630d178575d1c1e983cefa6fdcd6b3b5`. Signed with the same certificate as build 14. Local API screening, queue and lyric tests passed.

[Android 6 UI checks](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50598237960) ran the signed APK on x86 with 1 GB configured RAM. Verified the Settings list, Software Update, offline notes, listening chart and About. Changed presets and checked playback controls, transitions and stop in the player menu. Selected a wallpaper, rotated, flipped, previewed, reset and applied it. Reopened the editor after restarting the app. These checks don't measure acoustic output or physical Lenovo device performance.
[Live update test](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50599104660) passed directly from published build 14. The emulator permitted external installations. Software Update found build 15, Android showed the confirmation prompt, the installed version code became 15 and the selected music folder remained available. Playback state was active after selecting the test WAV. An earlier runner had exhausted its unauthenticated GitHub API quota and could not check for releases.


# Lunera Lite 1.0.0 build 14

The signed APK is 98,798 bytes. SHA-256 `5c6f157b5f479e073facba889560e7ee7529eaa864089f91df580c7082ac768a`. Static APK and API checks, signing verification and queue and lyric tests passed.

The [build 12 download diagnostic](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50589084523) reproduced a TLS certificate path error on Android 6. The release API was reachable. The same APK parsed correctly with both .tmp and .apk file names. Build 14 uses a GitHub Contents API mirror on older devices, checks the digest against release metadata and verifies package identity and signature before installation.
[Live updater test](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50589862345) passed on Android 6. Started with published build 12 and installed the signed updater repair (internal 13) over it via adb. The repair is distinct from the original build 13 and has SHA-256 e12405c901ce7173e8cae0923d79c56bccf0480b9c89dfd5ef4674a6fe680dd7. From the repair, checked GitHub in the app, tapped Update and install, confirmed the Android installer, verified versionCode 14, reopened the library and verified playing media session state. The emulator allowed installs from external sources. This is not a claim that original build 12 can independently update over the affected TLS connection.


# Lunera Lite 1.0.0 build 13

- APK size 98,798 bytes, SHA-256 `994180383872597feceb9378aa22cffcfb2ac01bb6ffb6b95d370c285f0fbe1f`.
- Same package, certificate and Android 6 minimum as build 12. Only the Android version code advances to 13.
- Passed local APK and API screening, queue order and lyrics checks.
- [Signed Android 6 controls test](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50588143062) passed on a 1 GB x86 emulator. Checked the player layout, device controls, volume, quality selection, icon editing, timer countdown, finish-song selection, turn off and cancel. This short test did not wait for expiry.
- Test hardware limitations include physical Bluetooth routing, manufacturer audio policies and Lenovo-specific firmware. Quality is a stored preference. It does not transcode local audio.

## Historical results for Lunera Lite 1.0.0 build 12

The signed APK is 94,702 bytes. Build 11 was 20,592,216 bytes. Sizes refer to downloads, not RAM.

- Package `org.grimmoir.luneralite`, min SDK 23, target 36.
- SHA-256 of APK `a18238eb1ecd10cc55ca9ed45bbaf0e415296e6ca34bcc0c652dedf7a75b7c82`.
- SHA-256 of signer `1852c4a54629160756c218eff3ec3bb316667b8a2f3e4de25943909ec0491dc0`.
- Verified Android 6 signing, screened method references against SDK metadata and ran OrderTest and LyricLinesTest.

## Android 6 emulator

[Upgrade and library stress jobs](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50582152040) used x86, 1 GB configured RAM and a 1080 × 1920 display. The tests used the signed release APK.

- Installed build 11, selected Music and played a WAV. Updated in place with adb install -r. Opened the existing folder selection, played the same song and checked the active media session.
- Indexed 96 MP3s, including 16 with 4096 × 4096 embedded pictures, plus the WAV. Confirmed 97 songs on screen. After three force-stops, Android reported launch times of 824, 769 and 768 ms. These are Activity Manager TotalTime readings, not time to finish scanning.
- Total PSS after those launches was 11,471 to 11,629 KiB. After ten next-track commands, the player showed Track11, the media session reported playing and total PSS was 16,493 KiB. No fatal exception appeared in either job.
- After the library settled, gfxinfo counted zero frames over eight idle seconds. This is not a scrolling benchmark.

These results cannot establish performance on Lenovo firmware. The emulator had no audible output. The tests do not establish physical audio quality, battery life, exhaustive migration or installation of a future release through the app.

[Permission and update check](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50582580733) passed. Denied storage on first launch, tapped retry, granted access, selected Music and checked for updates over the network. The app reported the latest version.

[Navigation and playback](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50582918964) passed at 720 × 1280. The earlier automation stalled reading accessibility data during playback. The passing run reused the play button coordinates to pause and verified both session states. It covered Focus, favourites, playback controls, queue, background playback, search, light and dark themes, selecting and resetting a custom photo and banner editing. The APK did not change between runs.
