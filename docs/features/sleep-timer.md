# Sleep timer

Milestone: 0.5.0. The playback service owns the timer, so it keeps running after Now Playing closes.

## Behavior

- Presets: 5, 10, 15, 30, 45, 60, and 90 minutes. A custom value from 1 to 360 minutes. Or the end of the current track.
- Extend adds 5 minutes. From end-of-track mode that becomes a 5-minute timer. Cancel clears the timer and leaves playback as it is.
- Fade is optional. Over the last 30 seconds the service multiplies the ReplayGain and crossfade volume by a straight ramp from 1 to 0. After the pause, that multiplier returns to 1 so the next play is at the normal level.
- End of track pauses at the end of this playthrough, including when repeat is set to one. It does not wait for the rest of the queue.
- The last chosen duration and the fade switch are stored in DataStore. An armed deadline is not restored after the process dies.

## Where it lives

- `SleepTimer` in `:shared:player:api` is the clock, the fade curve, and the session snapshot. Tests pass a fake clock.
- `NavaPlaybackService` ticks that object, applies the volume, pauses on a timed deadline, and pauses just before a track ends. Custom session actions `SLEEP_START`, `SLEEP_EXTEND`, and `SLEEP_CANCEL` call the same object. Only the app's own package may send them. Session extras carry the mode, fade flag, deadline, and remaining time.
- Now Playing reads the shared `SleepTimer` state. The sheet sets the timer. The chip shows the countdown, add 5 minutes, and cancel.

`docs/algorithms/sleep-timer.md` still describes an older 10-second fade and an end-of-queue mode. This feature does not implement end of queue.
