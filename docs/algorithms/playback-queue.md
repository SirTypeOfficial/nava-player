# ALG-05 Playback queue, shuffle, repeat, resume

- Module: `:shared:player:api` (`QueueManager`)
- commonMain: yes
- Phase: Phase 1
- Credit: the user-queue zone and "shuffle does not reorder that zone" follow GramMusic `PlayerEngine`.

`QueueManager` is synchronous. The player service is the only caller of `onTrackEnded`. Persistence is the repository writing `QueueSnapshot` plus `positionMs`, debounced, not this class.

## State

```text
entries: the order the user sees and the player walks
unshuffled: the order before shuffle, same entry ids
currentIndex: index into entries
shuffle: Boolean
repeat: Off | All | One
```

An entry has `entryId` (uuid string), `copyId`, and `origin` (`Context` or `UserQueue`).

The user-queue zone is the contiguous run of `UserQueue` entries that starts at the first `UserQueue` entry after `currentIndex`, or at `currentIndex + 1` if that entry is `UserQueue`. Entries before the current item are history and are not reshuffled.

## Operations

```text
play(request):
  entries = request.copyIds.map { context entry with a new id }
  unshuffled = entries
  currentIndex = clamp(request.startIndex, 0, entries.lastIndex)
  if entries is empty: currentIndex = -1
  shuffle = request.shuffle
  if shuffle: shuffleUpcoming()
  # a new play drops any previous user-queue items

playNext(copyId):
  insert a UserQueue entry at currentIndex + 1 in both entries and unshuffled
  if nothing is playing, this is equivalent to play([copyId])

addToQueue(copyId):
  # after the current item and after existing UserQueue entries that follow it,
  # before the next Context entry
  insert at that index in entries and at the matching place in unshuffled

move(from, to):
  move the entry in `entries`
  move the same entryId inside `unshuffled` to the matching relative position
  adjust currentIndex if the current entry moved

removeAt(index):
  if the removed entry is current and it was the last item: queue becomes empty
  if the removed entry is current: the next item slides into currentIndex and the player loads it
  if the removed entry is before current: currentIndex -= 1
  remove that entryId from unshuffled

setShuffle(on):
  shuffle = on
  if on: shuffleUpcoming()
  if off: rebuild `entries` as history (entries before current, unchanged) +
          the current entry +
          the unshuffled order of everything that is still upcoming

shuffleUpcoming():
  prefix = entries[0..currentIndex]
  rest = entries[currentIndex + 1 .. end]
  user = rest.filter { origin is UserQueue } in their current relative order
  context = rest.filter { origin is Context }
  fisherYates(context) with an injected Random
  # interleave by placing the user-queue block first, then the shuffled context
  entries = prefix + user + context

cycleRepeat():
  Off -> All -> One -> Off

onTrackEnded():
  if repeat is One: stay on currentIndex, position 0, play
  else:
    next = currentIndex + 1
    if next > lastIndex:
      if repeat is All and entries is not empty: next = 0
      else: pause, stay on the last index
    else: currentIndex = next

skipNext():
  same as onTrackEnded but Repeat One still advances
  if repeat is Off and there is no next item: return null

skipPrevious(positionMs):
  if positionMs > 3000: stay, seek 0, return currentIndex
  if currentIndex > 0: currentIndex -= 1
  else: stay, seek 0
  Repeat One does not trap previous

jump(index):
  currentIndex = index
```

Fisher-Yates uses `kotlin.random.Random` passed into the function under test. Production uses `Random.Default`. Tests pass a seeded `Random(1)` and assert the exact permutation for a 4-item list so the implementation cannot "shuffle" by sorting.

Empty queue: `currentIndex` is -1, `stop` clears entries, the mini player hides.

## Resume snapshot

The service stores:

- `entries` in current display order
- `unshuffled` entry ids in order
- `currentIndex`, `positionMs`, `shuffle`, `repeat`, `contextLabel`

On launch, if `resumeOnLaunch` and the snapshot has entries:

- Restore the objects. Do not reshuffle.
- Session file ids are already absent from the model.
- If `positionMs` is within 2000 ms of `durationMs` and duration is known and &gt; 0, advance as `onTrackEnded` and set position 0.
- Start paused. The user presses play. Do not auto-play on cold start.

A play counted for stats: the service emits `listened(copyId)` once per `entryId` visit when position crosses `min(30_000, durationMs / 2)`. The repository adds one play to the cluster. Repeating the same entryId without leaving it does not count twice. Leaving and coming back can count again.

## Gapless

Not inside `QueueManager`. The Android service, when gapless is on and repeat is not One, prepares `entries[currentIndex + 1]` as the next media item. When repeat is All and this is the last item, the next media item is `entries[0]`, unless stop-at-end is on. Autoplay off at the last item prepares nothing. Autoplay on at the last item reports next-up and does not invent an id. Repeat One prepares no other item. `decideTrackEnd` and `gaplessSuccessor` in `QueueAdvance.kt` are the pure rules.

## Autoplay and stop at end

Autoplay is stored in DataStore (default on). Stop-at-end is session-only and clears when it fires.

- A later queue item always advances. Stop-at-end does not drop those items.
- On the last item, stop-at-end pauses and clears the flag. That beats Repeat All and Autoplay.
- On the last item, Repeat All wraps when stop-at-end is off.
- On the last item, Repeat Off and Autoplay on stays put and reports `FillNextUp`.
- On the last item, Repeat Off and Autoplay off pauses.
- Clear removes upcoming context rows and keeps the current row and the user-queue zone.
- Save builds a playlist from the upcoming rows in the order on screen. The name starts as the context name.

## Complexity

Queue edits are O(n) list operations. n is the context the user pressed play on. Shuffle is O(n). Do not copy artwork into the queue entry. Entries store ids only.

## Test cases

| # | Action | Expected |
|---|---|---|
| 1 | play [A,B,C] start 1 | current is B, entries A,B,C |
| 2 | play again [D] | queue is [D] only |
| 3 | play [A,B,C] at 0, playNext(Z) | entries A,Z,B,C and Z is UserQueue |
| 4 | then addToQueue(Y) | A,Z,Y,B,C |
| 5 | shuffle on | A stays, Z then Y stay in that order, B and C may swap and both come after Y |
| 6 | shuffle off | Upcoming context returns to unshuffled relative order. User-queue items stay ahead of them |
| 7 | repeat One, onTrackEnded | Index unchanged |
| 8 | repeat Off at last item, onTrackEnded | Stays, paused flag is the service's job; the manager reports no next index |
| 9 | repeat All at last item | Index 0 |
| 10 | previous at 4000 ms | Same index, seek 0 |
| 11 | previous at 1000 ms, index 2 | Index 1 |
| 12 | previous at index 0 | Seek 0 |
| 13 | remove current when a next item exists | Next item becomes current |
| 14 | remove last remaining | Empty queue, index -1 |
| 15 | seeded shuffle of 4 context items | Exact order for `Random(1)` locked by the test |
| 16 | restore snapshot with shuffle already on | Order unchanged, no second shuffle |
| 17 | position 179000 of 180000 | Restore advances |
| 18 | listen threshold | Crossing 30 s emits one event, seeking around 30 s without leaving does not emit a second |

Auto-skip of a failed item uses `skipNext` and a counter in the service, capped at `entries.size - 1` consecutive skips. That counter is Android-side and has a unit test on a small helper `SkipBudget` in commonMain: `fun recordFailure(consecutive: Int, queueSize: Int): SkipDecision` returns `Skip` while `consecutive < queueSize - 1`, otherwise `Pause`.
