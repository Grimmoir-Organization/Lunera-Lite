# Lunera Lite 1.0.0

[Install the latest signed APK](https://github.com/Grimmoir-Organization/Lunera-Lite/releases/latest/download/Lunera-Lite-1.0.0.apk) · [Validation](VALIDATION.md)

Build 17 is a native Android music player for Android 6.0 and later. Music stays on the device. Internet access is used for GitHub release checks and downloads.

### Getting started

1. Install over your current signed Lite build to keep app data. Allow music or storage access.
2. If the folder picker opens, select the folders you want and tap **Apply**. Change your selection later in Settings. Lite reads the Android media index. Files missing from that index may take time to appear.
3. Tap a song to play. Tap the mini player for the full controls. Use Focus to return to the playing song, or tap the three dots for song actions.
4. Choose **Settings → Appearance → Custom image background** to add a picture. You can also edit a folder banner.

On upgrade, Lite attempts to import selected folders, favourites, local playlists and recent history from the old private files. This depends on matching paths and MediaStore IDs. Check your selections after updating. The old queue, usage records and some preferences including the wallpaper may need to be set up again. Uninstalling clears private app data.

### Design and performance

The app uses Android Views and MediaPlayer. It opens directly to the library. No bundled UI runtime, fonts, language dictionaries, animated splash screen or blur renderer. Library queries run on a worker. The artwork queue is bounded and images are sampled for their display size. Sound controls depend on the audio effects available on the device.

Under **Settings → Software Update**, check GitHub releases manually or allow periodic network checks. Android controls their timing. Allow notifications in system settings for alerts. Downloads are checked against the GitHub asset digest, package identity, build number and signing certificate before Android prompts for installation.

### Build

Install a JDK, Android SDK Platform 36 and Build Tools 36.0.0. Set ANDROID_HOME and run `bash build.sh` for build/unsigned.apk. To sign locally set LITE_STORE and LITE_PASS_FILE to private paths outside the repository. Never commit keys or passwords.

Run the Android 6 workflow for a disposable test install. See tests/device.sh for the UI sequence. Run it only on a disposable emulator. It changes display settings and creates sample media.

### Player controls

Tap the broadcast icon on Now playing to open Audio devices. Tap the volume percentage to reveal the slider, or use the hardware buttons. Hold the device card to change the device name or icon. Android 9+ can request a preferred MediaPlayer output. On older phones the system controls routing. The list and current route depend on the outputs Android exposes. The Auto, High and Low preference is saved, as in Lunera 2.1.10.3. Local files keep their original encoding.

Sleep timer opens a 5–120 minute slider in five-minute steps. OK applies edits, Cancel discards them, and Turn off cancels a running timer. With Finish the song enabled, playback continues to the next natural track boundary after expiry.

### Android 6 update compatibility

Some older Android trust stores reject the GitHub release download host. If build 12 or 13 cannot download an update, install the latest signed APK over the existing app once. Keep app data by leaving the old installation in place.

For new releases, publish the identical signed APK as VERSION_CODE.apk in the lite-updates branch and attach it to the GitHub release with a v1.0.0-build.VERSION_CODE tag. Keep the mirror below the GitHub Contents API inline limit of 1 MiB. Android 6 and 7 try the API first and use a user-confirmed PackageInstaller session. A trusted HTTPS connection, release SHA-256, matching signature, package and version checks are required. No custom trust policy is used.

### Build 17

- Tap or drag across the full slider height. Equalizer has a gain curve, a zero marker and **Reset to default** to flatten all bands and disable processing.
- **Listening & app usage** now compares seven days with a daily average and peak day.
- Automatic checks use a 15-minute schedule when online. Android can defer jobs. **Later** silences reminders for that release for 24 hours. Manual checks still work. After upgrading, dismiss the current build notes with **OK**.

### Build 16

The Audio devices panel follows stable Lunera 2.1.10.3 with a centered surface, rounded device card and volume level. Long-press the card to personalize it. The slider is tucked behind the percentage.

Playback supplies sampled album artwork or a moon fallback to Android’s media session. Android 6–11 get compact and expanded layouts with direct transport controls. Tap the track to return to Now playing. Android 12 and later use the system media template. Lock screen visibility and the final layout depend on Android and the device manufacturer. Artwork is loaded on a single worker with one pending request. There is no notification progress polling.

### Build 15

- Find playback controls, song transitions and Stop playback in the Now playing three-dot menu. The EQ presets use the bands supplied by the device. Flat resets the gains.
- Under Appearance, choose a background photo. Pinch to zoom, drag to reframe, flip or rotate and adjust dimming. Tap Preview and then tap the photo to return. Apply saves a sampled private copy. The source image is unchanged.
- Under Listening & app usage, select a day for its listening time. Seven local calendar slots are retained, separate from all-time totals. Older playback contributes only to the totals.
- Software Update includes offline notes for the installed build. About includes the build, project, license and crash report.
