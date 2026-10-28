# ALG-06 Sleep timer

p11 ships a smaller machine than the sketch below. See `docs/features/sleep-timer.md`. Presets include 5/10/15/30/45/60/90 and a custom minute count. The optional fade is the last 30 seconds, not 10. End of queue is not implemented. The playback service owns the clock.

- Module: `:shared:player:api`
- commonMain: the state machine. The Android service performs the pause and the fade.
- Phase: Phase 2. Not part of the Phase 1 `PlayerController`.

## States

```mermaid
stateDiagram-v2
  [*] --> Off
  Off --> Armed: start
  Armed --> Off: cancel
  Armed --> Fired: deadline reached
  Fired --> Off: pause completed
  Armed --> Armed: track ended and mode is EndOfTrack
```

## Request

```kotlin
sealed interface SleepTimerRequest {
    data class AfterMinutes(val minutes: Int) : SleepTimerRequest
    data object EndOfTrack : SleepTimerRequest
    data object EndOfQueue : SleepTimerRequest
}
```

`minutes` is one of 5, 15, 30, 60 in the UI. The state machine accepts any integer from 1 to 360 so tests are not stuck to presets.

Fade: the last 10 seconds before a timed deadline, the service reduces volume linearly from the current volume to 0, then pauses and restores volume. `EndOfTrack` and `EndOfQueue` do not fade, they pause at the boundary. If the remaining time when armed is under 10 seconds, fade for whatever remains.

## Machine

```text
data class SleepState(val mode, val deadlineEpochMs or null, val endWhenQueueEnds: Boolean)

fun arm(request, now, positionMs, durationMs):
  AfterMinutes -> deadline = now + minutes * 60_000, mode = Timed
  EndOfTrack -> deadline = null, mode = EndOfTrack
  EndOfQueue -> mode = EndOfQueue

fun onTick(now):
  if mode is Timed and now >= deadline: return Fire
  if mode is Timed and deadline - now <= 10_000: return Fade(remaining)
  return Hold

fun onTrackEnded(isLast, repeat):
  if mode is EndOfTrack: return Fire
  if mode is EndOfQueue and (isLast or repeat is Off and isLast): return Fire
  if mode is EndOfQueue and repeat is All: do not fire, the queue does not end
  return Hold

fun cancel(): Off
```

Repeat One with `EndOfTrack`: fire at the end of the current playthrough. The service pauses instead of looping, for that one ending. After the fire, repeat behavior returns to normal on the next user play.

## Persistence

Store `mode` and `deadlineEpochMs` in DataStore. On process start, if mode is Timed and the deadline is still in the future, restore `Armed`. If the deadline is past, pause immediately if playback resumes, then clear the timer. `EndOfTrack` and `EndOfQueue` do not survive process death: clear them. The user is not in the middle of a gesture they can see.

## Complexity

O(1) per tick. The service ticks once a second while armed, not every frame, except during fade, when it updates volume every 100 ms.

## Test cases

| # | Action | Expected |
|---|---|---|
| 1 | Arm 15 minutes at t=0 | Fire at t=900_000, not before |
| 2 | At t = deadline - 10_000 | `Fade` |
| 3 | At t = deadline - 10_001 | `Hold` |
| 4 | Cancel | Off, and a later tick does not fire |
| 5 | EndOfTrack, onTrackEnded | Fire |
| 6 | EndOfQueue, middle track ended | Hold |
| 7 | EndOfQueue, last track, repeat Off | Fire |
| 8 | EndOfQueue, last track, repeat All | Hold |
| 9 | EndOfTrack, repeat One | Fire, and the contract says the service must not loop that ending |
| 10 | Restore with deadline in the future | Armed |
| 11 | Restore with deadline in the past | Fire once, then Off |
| 12 | minutes 0 | Reject, stay Off. The UI does not send it |

The service test is a fake clock. No `delay` in the unit test.
