# Using Lunera Lite

## Getting started

1. Install over your current signed Lite build to keep app data. Allow music or storage access.
2. If the folder picker opens, select the folders you want and tap **Apply**. Change your selection later in Settings. Lite reads the Android media index. Files missing from that index may take time to appear.
3. Tap a song to play. Tap the mini player for the full controls. Use Focus to return to the playing song, or tap the three dots for song actions.
4. Choose **Settings → Appearance → Custom image background** to add a picture. You can also edit a folder banner.

On upgrade, Lite attempts to import selected folders, favourites, local playlists and recent history from the old private files. This depends on matching paths and MediaStore IDs. Check your selections after updating. The old queue, usage records and some preferences including the wallpaper may need to be set up again. Uninstalling clears private app data.

## Design and performance

The app uses Android Views and MediaPlayer. It opens directly to the library. No bundled UI runtime, fonts, language dictionaries, animated splash screen or blur renderer. Library queries run on a worker. The artwork queue is bounded and images are sampled for their display size. Sound controls depend on the audio effects available on the device.

Under **Settings → Software Update**, check GitHub releases manually or allow periodic network checks. Android controls their timing. Allow notifications in system settings for alerts. Downloads are checked against the GitHub asset digest, package identity, build number and signing certificate before Android prompts for installation.

## Player controls

Tap the broadcast icon on Now playing to open Audio devices. Tap the volume percentage to reveal the slider, or use the hardware buttons. Hold the device card to change the device name or icon. Android 9+ can request a preferred MediaPlayer output. On older phones the system controls routing. The list and current route depend on the outputs Android exposes. The Auto, High and Low preference is saved, as in Lunera 2.1.10.3. Local files keep their original encoding.

Sleep timer opens a 5–120 minute slider in five-minute steps. OK applies edits, Cancel discards them, and Turn off cancels a running timer. With Finish the song enabled, playback continues to the next natural track boundary after expiry.

## Android 6 update compatibility

Some older Android trust stores reject the GitHub release download host. If build 12 or 13 cannot download an update, install the latest signed APK over the existing app once. Keep app data by leaving the old installation in place.


