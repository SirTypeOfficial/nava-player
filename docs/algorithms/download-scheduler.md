# ALG-04 Download scheduler and cache eviction

- Module: `:shared:download`
- commonMain: yes
- Phase: scheduler and cache unit tests in Phase 1. The playback driver uses `setPlaybackPlan`. The bulk UI uses `Explicit` in Phase 3.
- Credit: the lane rules and backoff are derived from GramMusic `DownloadScheduler`.

The scheduler does not start network work. A driver asks `nextAdmissible` and reports `didFinish` / `didFail`. Time is an argument, `nowEpochMs`, so tests do not sleep.

## Constants

| Name | Value |
|---|---|
| `maxConcurrent` | 3 shared slots |
| `maxPlaybackLane` | 2 slots that only `Current` and `Next` may use |
| Playback backoff seconds | 0.5, 1, 2, 4, 8 |
| Bulk backoff seconds | 2, 5, 15, 30, 60 |
| Playback `maxAttempts` | no ceiling (`Int.MAX_VALUE`) |
| Bulk `maxAttempts` | 8 |

`Current` and `Next` use the playback backoff and the playback lane. `Upcoming` and `Explicit` use the bulk backoff. `Upcoming` does not use the playback lane.

## State

Pending list sorted by priority (Current first) then `sequence` ascending. `activeShared` and `activeLane` are disjoint sets. `inFlight` maps a key to the entry that `start` removed from pending.

## Operations

```text
submit(copy, key, priority, now):
  if key is pending:
    explicit flag OR= (priority == Explicit)
    if priority is more urgent than the stored one:
      store it
      if the new priority uses the playback lane: readyAt = min(readyAt, now)
    sort
    return
  if key is active:
    update the in-flight record the same way, but do not move it between lanes
    return
  append a new entry with the next sequence, readyAt = 0
  sort

setPlaybackPlan(ordered, now) -> dropped keys:
  # ordered[0] is current, [1] is next, the rest are upcoming, cap the driver at 5 items
  plan = those keys
  drop pending entries that are not explicit and whose key is not in the plan
    and whose priority is Current, Next, or Upcoming
  also report active non-explicit entries that are not in the plan
  then submit each ordered item at its priority
  return the dropped keys so the driver can cancel those TDLib transfers
  cancelling a transfer does not delete bytes

nextAdmissible(now):
  sharedHasRoom = activeShared.size < maxConcurrent
  laneHasRoom = activeLane.size < maxPlaybackLane
  return the first pending entry where readyAt <= now and
    (priority uses the lane and laneHasRoom) or sharedHasRoom

start(key):
  remove from pending
  if priority uses the lane and lane has room: put in activeLane
  else put in activeShared
  remember inFlight

didFinish(key):
  remove from both active sets and inFlight and pending

didFail(key, retryable, now):
  remove from active
  if key is unknown: return GivenUp
  if not retryable: return GivenUp
  attempts += 1
  if attempts >= maxAttempts for that priority: return GivenUp
  readyAt = now + backoff(attempts) * 1000
  put back on pending
  return RetryScheduled

backoff(entry):
  table = playback table if priority is Current or Next else bulk table
  index = clamp(attempts - 1, 0, table.lastIndex)
  return table[index]

revive(now):
  every pending readyAt in the future becomes now, attempts = 0

playbackProtectedKeys:
  every key that is Current or Next, pending or in flight
```

Priority only moves toward `Current`. A later `submit` at `Explicit` does not demote a `Next`.

`isWorthRetrying` for the driver: cancellation, deleted message, unsupported format, and bad credentials are not worth retrying. Timeouts, 5xx-equivalent TDLib errors, and unknown errors are worth retrying.

## Cache eviction

```text
fun evict(entries, budgetBytes, protectedKeys):
  keep = entries that are explicit or whose key is in protectedKeys
  pool = the rest, sorted by lastAccessEpochMs ascending
  used = sum(keep.bytes) + sum(pool.bytes)
  victims = []
  for entry in pool:
    if used <= budgetBytes: break
    victims.add(entry)
    used -= entry.bytes
  return victims
```

The driver deletes victims through TDLib `deleteFile`. It does not delete protected or explicit entries. `explicit` is reserved for Phase 3. In Phase 1 every stream entry is `explicit = false` except the protected set passed from the scheduler.

Budget 0 clears everything that is not protected or explicit.

## Complexity

`submit` is O(p log p) because it sorts the pending list. `submitAll` sorts once. Pending length is bounded by the queue lookahead plus explicit jobs, not by the whole library. `nextAdmissible` is O(p) and pending is sorted, so it returns on the first eligible row. `evict` is O(n log n) in the number of cache entries.

## Test cases

| # | Setup | Expected |
|---|---|---|
| 1 | Shared pool full of Explicit, submit Current | `nextAdmissible` returns Current because the lane is free |
| 2 | Lane full with Current and Next, pool has room, submit Upcoming | Upcoming is admissible on the shared pool |
| 3 | Lane full and pool full | `nextAdmissible` is null |
| 4 | Submit Explicit then submit the same key as Next | Priority becomes Next, readyAt is not left in the future |
| 5 | Active Explicit, submit Current for the same key | In-flight priority record becomes Current. The set it occupies does not change until it finishes |
| 6 | Plan [A, B], then plan [B] | A is in the dropped list if A was not explicit |
| 7 | Plan [A], A was explicit | A is not dropped |
| 8 | `didFail` retryable on Upcoming | That key is pending with readyAt in the future. Another key is still admissible |
| 9 | `didFail` not retryable | `GivenUp`. The other key remains |
| 10 | Playback fail attempts | Never `GivenUp` solely because of the attempt count. A test with 20 failures still returns `RetryScheduled` |
| 11 | Bulk fail 8 times | The 8th failure is `GivenUp` |
| 12 | `revive` | readyAt is now and attempts are 0 |
| 13 | Protected keys | Include pending Next and active Current. Do not include Explicit that is not current |
| 14 | Evict under budget | Oldest non-protected entries returned. Protected entry older than the others is kept |
| 15 | Explicit entry | Kept even if the budget is 0 |
| 16 | FIFO | Two Upcoming submits, the lower sequence starts first when priorities match |

Backoff values are asserted exactly, in milliseconds: 500, 1000, 2000, 4000, 8000 for playback.
