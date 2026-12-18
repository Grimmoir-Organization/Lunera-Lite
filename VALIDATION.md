# Lunera Lite 1.0.0 stable · build 10

The [clean source build](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50296157120) from Lunera 2.1.10.3 passed the Android 6 smoke test. The [signed Android 11 fresh install](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50301193517) and [signed Android 6 upgrade from build 9](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50302073883) passed in separate jobs. The upgrade installed over an empty database. Tests covered folder selection, media session playback, settings, player controls, song options and a live update check. Update installation via the in-app prompt and migration of a populated library were not tested.

On API 23 the accessibility tool intermittently reported a null root on the player screen in both builds. The first upgrade check and two comparison attempts failed at that step. The upgrade passed with retries. The [completed comparison](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50303173210) paused after the player measurement to read the controls, then verified resume and background playback.

## Android 6 emulator results

Each row represents one eight-second sample for each clean install on the same 1080 × 1920 software-rendered emulator. CPU ticks measure only the app process. PSS estimates resident memory attributed to the app.

| Screen | CPU ticks 9 → 10 | PSS KiB 9 → 10 | Frames 9 → 10 |
| --- | --- | --- | --- |
| Idle library | 0 → 0 | 118358 → 117465 | 0 → 0 |
| Mini player | 21 → 21 | 126205 → 126339 | 0 → 0 |
| Expanded player | 61 → 61 | 173749 → 171409 | 48 → 48 |
| Background playback | 21 → 23 | 131560 → 129668 | 0 → 0 |

Both builds missed 24 of 48 expanded-player frame deadlines. These samples show no clear speed improvement. The generated track was a silent WAV. Physical Lenovo K3 Note responsiveness, real audio output, large libraries, wallpaper performance and battery life remain unverified.

## Signed APK

- Package `org.grimmoir.luneralite`, Android API 23+, build 10, 22,206,325 bytes
- SHA-256 `dbb21eed57ef594e44c9735441f78d9d837e2b9e6dd979eeae9718f63814a8d4`
- Signing certificate SHA-256 `1852c4a54629160756c218eff3ec3bb316667b8a2f3e4de25943909ec0491dc0`
- APK signatures v1 and v2 verified
