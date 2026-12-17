# Lunera Lite 1.0.0 (7)

- [Clean build and Android 6 fresh install](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50056781923) with a temporary signing key.
- [Signed APK checks](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50113165765) on Android 6 over build 6 and fresh on Android 11. The tests verify the APK digest, signing certificate, package, version and minimum SDK. They select a music folder, play a silent WAV, open the player, navigate through Settings, Player & audio, Playback controls, Appearance and Song options, then check the media session after pressing Home. Both sessions were playing after 50 seconds. Permissions were granted on installation.
- APK SHA-256 `548d66008c488cb046812cd5880a458ebd413bbd83263a1ec2794d63b2bf512e`

The tests use emulators. They do not establish physical audio quality, custom background persistence, migration from a populated library, battery consumption, or the appearance of every theme on a Lenovo K3 Note.

[Android 6 at native 1080 × 1920](https://github.com/Grimmoir-Organization/Lunera-Lite/actions/runs/50114150828) passed the same signed upgrade and navigation checks. The fallback initial filled its cover normally. An earlier emulator using a forced display override rendered the initial in a smaller tile.
