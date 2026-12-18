# Lunera Lite 1.0.0 · build 11

## Startup and library scan

The [clean Android 6 build](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50356684431) and [97-song test](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50356877230) passed. The [signed comparison](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50360050262) ran build 10 and then build 11 on the same 1080 × 1920 Android 6 emulator with software rendering. Both imported 96 generated MP3s and one WAV, including 16 tracks with 4096 × 4096 JPEG covers. Each passed three force-stop and restart cycles, seeking and ten rapid track changes. The test checked that 97 songs were visible after each restart.

| Measurement | Build 10 | Build 11 |
| --- | ---: | ---: |
| Cold activity launch times (ms) | 902, 1017, 1003 | 980, 934, 999 |
| Median process PSS after restart (KiB) | 112677 | 112053 |
| Process PSS after track changes (KiB) | 190759 | 181031 |
| APK size (bytes) | 22206325 | 20592216 |

Launch times use Android's am start -W TotalTime. These numbers do not measure the time to finish a full scan. Three launches do not establish a startup speed improvement. Neither build reproduced the reported Lenovo startup crash.

## Playback

Each row is one eight-second steady-state sample using a silent WAV. PSS estimates the resident memory attributed to the app. CPU ticks cover only the app process.

| Screen | CPU ticks 10 → 11 | PSS KiB 10 → 11 | Frames 10 → 11 |
| --- | --- | --- | --- |
| Idle library | 0 → 0 | 117903 → 119373 | 0 → 0 |
| Mini player | 20 → 22 | 126354 → 122949 | 0 → 0 |
| Expanded player | 57 → 61 | 170602 → 168642 | 48 → 48 |
| Background playback | 20 → 25 | 128438 → 126165 | 0 → 0 |

Both builds missed 24 of 48 expanded-player frame deadlines. CPU ticks increased in the playback samples. These results do not establish smoother playback or longer battery life. The tests do not cover physical Lenovo hardware, audible output, damaged SD cards or migration of a populated database.

## Update checks

The signed Android 11 fresh install passed. The Android 6 upgrade over an empty build 10 installation passed playback and navigation but the first live GitHub check failed, so the combined workflow is marked failed. The [repeat upgrade](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50361284215) passed including the live check with the identical APK. The original failure remains unexplained. The Android installer prompt was not exercised.

## APK identity

- Package `org.grimmoir.luneralite`, API 23+, version 1.0.0, build 11
- SHA-256 `24a8036dcab972bf71559dbe8158010e3e0e7127de9288002965e8e725518b7d`
- Signing certificate SHA-256 `1852c4a54629160756c218eff3ec3bb316667b8a2f3e4de25943909ec0491dc0`
- Signatures v1 and v2 verified
