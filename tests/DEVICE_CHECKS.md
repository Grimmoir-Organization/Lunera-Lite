# Lunera 1.8.2 device acceptance

These checks must be run on the installed 1.8.2 APK; source review alone does not establish device behavior.

1. Open the ellipsis on the player: a compact opaque rounded menu shows only speed/pitch, ringtone, edit tags, move and delete. Verify touch targets, large system font, light/dark appearance and narrow screens.
2. Open Sleep timer. Duration and Finish the song after the timer are visible. Current-song-only is absent. Turn off is hidden while inactive.
3. Set five minutes with the checkbox off. Confirm audio stops at expiry with the screen off and while another app is foreground. Check both decks if crossfade is enabled.
4. Set five minutes with the checkbox on and a song longer than five minutes. It must continue after the deadline and pause at the automatic song boundary. Also test Repeat one and the final track in the queue.
5. Cancel edits and verify the running deadline is unchanged. Reopen and press unchanged OK; the deadline must not restart. Change duration and confirm a new deadline. Turn off a pending song finish and verify it does not pause later.
6. Press notification X while playing, paused, waiting for audio focus, fading and finishing after a timer. Audio and the system media panel must close and remain closed after Bluetooth reconnect/volume changes. Reopen the UI: it must stay stopped until explicit Play, which restores the previous queue. The X check must include the phone's expanded quick-settings media panel.
7. Removing the app from Recents during active playback must continue audio normally. X must still close it afterward. App clear-cache and Android Force stop are separate operations.
8. Add/rename/remove audio and adjacent lyrics. Burst changes must settle into a current library; allow the 30-second coalescing window while active. Manual rescan should apply immediately. Verify folder selection and manual lyrics remain intact.
9. Profile a large library for at least 15 minutes with repeated song changes, background playback, screen off and rapid navigation. Compare frame stalls, ANRs, main-thread CPU, memory and wakeups with 1.8.1. Confirm paused playback no longer has a transition ticker. Measure battery over comparable sessions; no numeric gain is claimed without this comparison.
10. Verify About shows 1.8.2 / 10802 and the existing app updates without resetting playlists, folders or preferences.
