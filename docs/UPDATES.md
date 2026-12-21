# GitHub updates

[Updates.java](../app/src/main/java/org/grimmoir/luneralite/Updates.java) checks releases in the repository configured by ReleaseConfig. The foreground screen and scheduled checks share the release selector. Network availability and Android scheduling affect delivery. Users can turn automatic checks off or defer reminders for 24 hours.

## Release checklist

1. Increase `liteCode` in gradle.properties and set `liteName`. Both build routes use these values. Keep the Android ID and certificate unchanged.
2. Update the current build notes in UpdateScreen and the repository changelog. Run the [build checks](BUILDING.md) and [sign](SIGNING.md).
3. Put the identical signed file on the `lite-updates` branch under `<liteCode>.apk`. The older Android download path uses the GitHub Contents API. Keep the mirror under 1 MiB for inline delivery.
4. Publish a GitHub release using `v<liteName>-build.<liteCode>` with numeric version segments. For example, the first stable release uses `v1.0.0-build.18` and `Lunera-Lite-1.0.0.apk`. Attach the signed APK. Check GitHub's asset digest against the local SHA-256. A draft is invisible to the updater. Pre-releases require the corresponding setting.
5. From the previous installation, check for updates, confirm installation through Android and verify saved preferences, playback and the one-time notes.

The updater checks the download digest, package name, build number and signer before installation. UpdateFile exposes the cached APK for supported installers. On Marshmallow the app uses a PackageInstaller session. UpdateScreen holds the release notes shown after installation. The source workflow tests builds and does not publish releases.

## Patch releases from Build 24

Build 24 (1.1.1 stable) bootstraps patch support via a normal APK installation. Earlier builds, including preview 23, ignore patch assets. Keep publishing and mirroring the complete signed APK. Version names can contain three or four numeric components. Build codes must always increase.

For each supported origin, use the **exact distributed APK** and the newly signed compact build. For example, for a future Build 25:

```sh
python3 scripts/make_patch.py 24 Lunera-Lite-1.1.1.apk 25 Lunera-Lite-1.1.2.apk
```

Upload the resulting `Lunera-Lite-24-25.ldp` as an additional asset on the target GitHub release and under the same filename in the root of `lite-updates`. Compare both copies with the SHA-256 printed by the tool. Use the source and target codes appropriate to the actual release. Generate separate patches for skipped builds. Never reuse a delta for a different APK. Omit the patch if generation reports incompatibility or no size saving.

The Android 6 client downloads the matching patch from the Contents API mirror. Android 8+ uses the release asset. The app checks the GitHub digest, build pair and installed APK hash before copying or inserting DEX ranges. It restores the signed ZIP prefix and suffix verbatim and recompresses the DEX with raw DEFLATE level 6. The result must match the complete APK size and SHA-256 before the normal package, version and signing checks. A missing, damaged or incompatible patch (including a different compressor output) falls back to the verified APK. The installer still requests user approval.

The patch and fallback emulator jobs use temporary signing keys and local responses in a disposable build. The normal release does not include those fixtures. The patch reader limits the target to 1 MiB, the decoded DEX to 2 MiB and the number of commands to 65,536.
