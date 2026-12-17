# Lunera Lite 1.0.0 (8)

[Clean build and fresh install](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50125138483) on API 23 with a disposable certificate. Release comparison tests include numerical build ordering, downgrade rejection, preview eligibility and version matching. The emulator selected a local folder, scanned a silent WAV, started playback, navigated through Settings, Player & audio, Playback controls, Appearance and Song options, and checked the media session after pressing Home. The Software Update page queried the live GitHub release list.

[Android 6 transport test](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50125019697) used the same TLS helper and four root certificates as the app. It fetched the public GitHub release feed and downloaded the entire previous build through the GitHub asset redirect. Its SHA-256 matched the published checksum. This tests the network path. A full in-app upgrade requires a later signed release and installer approval.

The API 23–25 updater uses the public Sectigo Server Authentication E46 and R46 and ISRG X1 and X2 trust roots from the build system CA bundle. These are scoped to the updater. The default hostname verifier stays active. Recheck these roots when GitHub changes providers. Newer Android releases use system trust.

[Signed Android 6 upgrade and frame tests](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50128278788) cover installation over build 7 on Android 6. In the same run the Android 11 test started before MediaStore classified the fixture as music. The [separate Android 11 run](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50129313676) waited for classification and passed playback, but the live update query failed. The [Android 11 repeat](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50130332821) passed including the live check with the same APK. The earlier network failure remains unexplained. The test grants Android permissions at install time and checks the live feed. The APK has version code 8, minimum API 23 and the previous Lite signing identity.

- Size in bytes is 22,284,149, down from 35,572,121. Kuromoji resources are absent.
- SHA-256 is `ac866a43c1f8de8814310fdbb444e329d13137994d0b6cc7d574352d5fe800a7`.

The emulator does not establish physical audio output, touch latency, performance with a large library or battery consumption on the Lenovo K3 Note.

## Untouched screens during an eight-second sample

The same Android 6 emulator ran each build after a clean install. The test reset gfxinfo before each sample. Ranges show both totals printed by Android in one sample.

| Screen | Build 7 frames | Build 8 frames |
| --- | ---: | ---: |
| Library before playback | 0 | 0 |
| Library with mini-player | 68–70 | 0 |
| Expanded player | 56–58 | 52 |

The expanded player still has progress and time updates. Its reported janky frame proportion stayed at 50% under software emulation. These counts measure redraws during playback, not interaction speed or device battery savings.
