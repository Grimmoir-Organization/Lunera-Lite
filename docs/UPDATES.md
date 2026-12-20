# GitHub updates

[Updates.java](../app/src/main/java/org/grimmoir/luneralite/Updates.java) checks releases in the repository configured by ReleaseConfig. The foreground screen and scheduled checks share the release selector. Network availability and Android scheduling affect delivery. Users can turn automatic checks off or defer reminders for 24 hours.

## Release checklist

1. Increase `liteCode` in gradle.properties and set `liteName`. Both build routes use these values. Keep the Android ID and certificate unchanged.
2. Update the current build notes in UpdateScreen and the repository changelog. Run the [build checks](BUILDING.md) and [sign](SIGNING.md).
3. Put the identical signed file on the `lite-updates` branch under `<liteCode>.apk`. The older Android download path uses the GitHub Contents API. Keep the mirror under 1 MiB for inline delivery.
4. Publish a GitHub release using `v<liteName>-build.<liteCode>` with numeric version segments. For example, the first stable release uses `v1.0.0-build.18` and `Lunera-Lite-1.0.0.apk`. Attach the signed APK. Check GitHub's asset digest against the local SHA-256. A draft is invisible to the updater. Pre-releases require the corresponding setting.
5. From the previous installation, check for updates, confirm installation through Android and verify saved preferences, playback and the one-time notes.

The updater checks the download digest, package name, build number and signer before installation. UpdateFile exposes the cached APK for supported installers. On Marshmallow the app uses a PackageInstaller session. UpdateScreen holds the release notes shown after installation. The source workflow tests builds and does not publish releases.
