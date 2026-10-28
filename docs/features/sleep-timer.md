# Sleep timer

Milestone: 0.5.0. The playback service owns the timer, so it keeps running after Now Playing closes.

## Behavior

- Presets: 5, 10, 15, 30, 45, 60, and 90 minutes. A custom value from 1 to 360 minutes. Or the end of the current track.
- Extend adds 5 minutes. From end-of-track mode that becomes a 5-minute timer. Cancel clears the timer and leaves playback as it is.
- Fade is optional. Over the last 30 seconds the service multiplies the ReplayGain and crossfade volume by a straight ramp from 1 to 0. After the pause, that multiplier returns to 1 so the next play is at the normal level.
- End of track pauses at the end of this playthrough, including when repeat is set to one. It does not wait for the rest of the queue.
- The last chosen duration and the fade switch are stored in DataStore.
- An armed timer is also written to `noBackupFilesDir/sleep-timer.txt` (the same atomic replace as the resume file). The file holds the mode, the fade flag, the absolute deadline in epoch milliseconds for a duration timer, and the media id for end of track. It is removed on cancel, when the timer fires, and when playback stops. Pause does not remove it.
- After process death, a duration timer whose deadline is still in the future is armed again for the time that is left. The fade still covers the last 30 seconds. If less than 30 seconds remain, the fade starts from that point. If the deadline has already passed, the file is removed, the saved queue is not loaded, and playback is not started. End of track is armed again only when the restored item has the same media id. Any other end-of-track record is dropped and playback can still resume.

## Where it lives

- `SleepTimer` in `:shared:player:api` is the clock, the fade curve, and the session snapshot. Tests pass a fake clock. `planSleepRestore` decides what to put back. `FileSleepTimerStore` writes `sleep-timer.txt`.
- `PlaybackResume` reads that file on start, next to the resume file. `NavaPlaybackService` still ticks the timer. Stopping the player clears it. Custom session actions `SLEEP_START`, `SLEEP_EXTEND`, and `SLEEP_CANCEL` call the same object. Only the app's own package may send them. Session extras carry the mode, fade flag, deadline, and remaining time.
- Now Playing reads the shared `SleepTimer` state. The sheet sets the timer. The chip shows the countdown, add 5 minutes, and cancel.

`docs/algorithms/sleep-timer.md` still describes an older 10-second fade and an end-of-queue mode. This feature does not implement end of queue.
