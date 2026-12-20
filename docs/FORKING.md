# Forking Lunera Lite

For a contribution to upstream, fork the repository and run the debug variant unchanged. You can develop without access to a release key.

## Publish a separate app

1. In [gradle.properties](../gradle.properties), choose a unique Android application ID in `liteId`. Both builds use this ID. Keep the Java namespace and fully qualified manifest class names unchanged. The provider authority follows the application ID.
2. Set the display label in [AndroidManifest.xml](../app/src/main/AndroidManifest.xml). Review the icon, About page, notification text, backup names and README links before distributing your fork.
3. Set `REPO` in [ReleaseConfig.java](../app/src/main/java/org/grimmoir/luneralite/ReleaseConfig.java) to your public GitHub owner and repository, for example `alice/my-lite-player`. This controls the API, release URLs and About links. The license link assumes the main branch.
4. Set `liteName` and a positive integer `liteCode` in gradle.properties. Update [the in-app notes](../app/src/main/java/org/grimmoir/luneralite/UpdateScreen.java) and [changelog](../CHANGELOG.md).
5. [Sign with your own key](SIGNING.md) and set up [your release feed](UPDATES.md). Test two successively numbered releases on a disposable device. Keep the first installation and its data in place.
6. Retain the license and attribution. See the [license](../LICENSE) for redistribution terms.

The Android identity, display label and APK filename serve different purposes. The update client expects a filename starting with `Lunera-Lite-`. If you change this convention, also change the asset filter in Updates.java and the output in build.sh.
