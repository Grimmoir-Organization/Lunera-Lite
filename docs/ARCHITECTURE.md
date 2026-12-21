# Code map

The [application module](../app) has one activity and two services. Android creates them using the component names in the [manifest](../app/src/main/AndroidManifest.xml). Keep these names stable across upgrades. The [Java package](../app/src/main/java/org/grimmoir/luneralite) contains the Android entry points and their screen controllers. Each controller receives the current Library instance. Package access lets them share view state without making it public.

## From storage to playback

1. **Library** handles permission results and schedules a scan. **data/Songs** queries MediaStore. **data/Upgrade** handles legacy files. **MusicFolders** applies selection and All Songs exclusions. **LibrarySearch** manages search and Focus.
2. **CollectionScreen** handles playlists and banners. **TrackActions** handles song menus, queue edits, tags, moving and deletion. **ImageLoader** requests sampled images from **data/Artwork**.
3. **Playback** owns the MediaPlayer, audio focus, media session and queue. **playback/Order** chooses the next index. **PlayerScreen** renders Now playing, queue, timer and lyrics. **lyrics/LyricLines** parses timed lyrics. Playback can continue after the activity leaves the screen.
4. **NowCard** publishes media controls from the service. Its layouts and drawables live in [res](../app/src/main/res). **Devices** manages output and volume. **TonePanel** uses the active audio session for equalization.
5. **analytics/Listening** records local daily totals. **Insights** renders the chart. **SettingsScreen** opens preferences, About and other screens. **BackupScreen** handles import and export. **BackgroundEditor** uses **ui/appearance/Backdrop**. Shared sliders and icons live under **ui/components**.

## State and maintenance

SharedPreferences named `library` stores selections and settings. Preserve existing keys or migrate them. Activity callbacks forward to controllers for photo picking, backup and edits. Release player resources in Playback and keep file reads off the UI thread. Diagnostics handles crash reporting. See [updates](UPDATES.md) for the notification, download and installation path.

Pure Java checks are in [app/src/test](../app/src/test). [Device scripts](../scripts/device) operate a disposable emulator through ADB. No instrumentation library is packaged in the player.

## Choice menus

[ChoiceMenu](../app/src/main/java/org/grimmoir/luneralite/ChoiceMenu.java) provides an anchored sort list with direction controls and a recycled list for playlist, folder and queue destinations. Library reads and saves the sort index and direction per tab. CollectionScreen and TrackActions supply destination names and selection callbacks. The create button occupies index zero for Playlists and Add to a queue. Saved queues and folders start directly at the first destination.

Run the sort, destinations and queues jobs in the Android 6 workflow to exercise selection persistence, light mode, playlist counts, folder confirmation and saved queue playback.

## Listening Insights

Insights renders a snapshot from the existing seven local day slots, lifetime counters and recent history. The period selector changes the pulse summary. The activity grid always compares the last seven days to their peak. Recent rotation follows the order of unique tracks still in the library. Folder and artist percentages use those tracks as their denominator. The share action sends only the selected period and duration to the Android chooser. There are no additional background tasks or history writes.
