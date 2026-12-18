# Lunera Lite 1.0.0 (9)

[Signed upgrade and performance run](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50222576992). The Android 6 install over build 8 and the performance comparison passed. The Android 11 fresh install passed playback and menu navigation, then the external release check failed. The upgrade installation used an empty database with permissions granted at install time.

## Android 6 emulator measurements

Each row is one eight-second sample per build, using the same emulator at 1080 × 1920 with software rendering. The WAV is silent. CPU ticks are the sum of user and system ticks for the app process, excluding Android services. PSS is the process's proportional share of resident memory at the end of the sample. The two gfxinfo counters produced the ranges below.

| Screen | CPU ticks 8 → 9 | PSS KiB 8 → 9 | Rendered frames 8 → 9 |
| --- | --- | --- | --- |
| Idle library | 6 → 1 | 122187 → 118254 | 0 → 0 |
| Playing in library | 34 → 28 | 132776 → 127398 | 0 → 0 |
| Expanded player | 70 → 64 | 177128 → 172761 | 52–54 → 44–46 |
| Background playback | 32 → 27 | 134036 → 128888 | 0 → 0 |

The expanded player still recorded 50% janky frames in both builds under software rendering. The counters measure steady-state redraws. They cannot establish scrolling latency, battery savings, stability with a large library, or whole-device responsiveness on a Lenovo K3 Note. The test does not measure audible output.

## APK identity

- Application ID `org.grimmoir.luneralite`, version 1.0.0, code 9, minimum SDK 23.
- Size 22,226,805 bytes.
- SHA-256 `00f9e0069f6617fc0ce7ccb77449b85a7ce0d535e607d19c549a8af6dab22f4e`.
- Signing certificate SHA-256 `1852c4a54629160756c218eff3ec3bb316667b8a2f3e4de25943909ec0491dc0`.

API 23–25 uses the updater-specific Sectigo E46 and R46 and ISRG X1 and X2 roots. The default hostname verifier remains active. Later Android versions use system trust. Recheck trust chains if GitHub changes providers.

[Clean build and API 23 fresh install](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50221523564) passed, including release comparisons, a generated WAV, playback, navigation, background playback and the in-app GitHub check.

The [Android 11 repeat](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50223323495) passed including the live update query with the same signed APK. The first network failure remains unexplained.
