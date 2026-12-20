# Building and testing

Use JDK 21, Android SDK Platform 36 and Build Tools 36.0.0. Point ANDROID_HOME to the SDK. The device minimum is API 23. Run commands from the repository root.

## Android Studio

Open the directory containing settings.gradle. Sync with the checked-in Gradle wrapper. First sync needs network access to Gradle, Google Maven and Maven Central. Use the debug variant for development.

```sh
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On Windows use gradlew.bat. Debug uses the local debug key and its own data. Production updates cannot replace a debug installation. The release variant is unsigned by default.

## Compact APK

Use Bash on Linux with the JDK, Android SDK and zip on PATH. The script uses aapt2, javac, D8 and zipalign. No Gradle download is needed for this path.

```sh
bash build.sh
python3 scripts/check.py
bash scripts/unit.sh
```

The build writes `build/unsigned.apk`. [Sign it](SIGNING.md) before installing. The Python check inspects DEX references, version and minimum SDK. The unit script runs queue and lyric assertions with assertions enabled. Run it explicitly since these are standalone Java programs.

## Device tests

Run **Actions → Android 6 playback and navigation → Run workflow** on your fork. It creates disposable API 23 emulators, sample music, temporary signing keys and test images. The scripts change display settings, storage and permissions. Avoid running them on a personal device. The update check needs access to GitHub and a configured release feed. A clean crash log and playback state do not measure audio quality or device-specific latency.
