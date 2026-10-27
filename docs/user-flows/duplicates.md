# UF-10 Duplicates review and the hide toggle

Phase: MVP is the toggle, the badge, and the version picker. The review screen S18 is Phase 3. The rules are ADR-0009 and `algorithms/duplicate-detection.md`.

## Flowchart

```mermaid
flowchart TD
  Scan[Sync finishes]
  Clusters{Any cluster?}
  Hint[One-time hint]
  Toggle[Hide duplicates switch]
  List[Library shows preferred only]
  Badge[Badge times N]
  Long[Long press Choose version]
  Pick[User pins a copy]
  Review[S18 Review]
  NotDup[Not duplicates]
  Scan --> Clusters
  Clusters -->|yes and hint not dismissed| Hint
  Toggle -->|on| List --> Badge
  Badge --> Long --> Pick
  Review --> NotDup
  Review --> Pick
```

## Steps

| Step | Detail | Phase |
|---|---|---|
| 1 | After the first sync that produces a cluster, Library shows a banner: "Some songs look like copies. You can hide the extras." Actions: Hide extras, Not now | MVP |
| 2 | Hide extras sets `hideDuplicates = true` and `hideHintDismissed = true` | MVP |
| 3 | Not now sets `hideHintDismissed = true` and leaves the toggle off | MVP |
| 4 | Settings and the Library overflow contain the switch. Default is off | MVP |
| 5 | When the switch is on, `LibraryRepository.songs` uses `HideMode.Hide`. The visible row is the preferred copy. If `clusterSize > 1`, the badge reads `×` plus the count | MVP |
| 6 | Long-press, Choose version, lists every copy: source badge, codec, bitrate, duration, size, "Preferred" on the winner | MVP |
| 7 | Tap a copy in that sheet: `setManualPreferred`, the list updates, playback does not change unless that row was the current queue item and the user also taps Play | MVP |
| 8 | S18 lists clusters with confidence, side-by-side comparison, Prefer, Not duplicates, and for local files Delete | Phase 3 |
| 9 | Not duplicates calls `markNotDuplicates` and recomputes. Both copies can appear even when hide is on | Phase 3 |
| 10 | Delete local file uses the system delete request and a confirm dialog. Never the default action | Phase 3 |
| 11 | L4 and L5 suggestions appear only on S18 and never change the library until the user confirms | Phase 3 / post-1.0 for L5 |

Nothing in this flow deletes a Telegram message.

## Edge cases

- Toggle on with zero clusters: the switch still works. The list looks the same. No error.
- A cluster of 3 where the user forbids one pair: the forbidden pair splits according to the algorithm. The third copy stays with whichever side the remaining edge attaches. If no edge remains, all three become separate.
- Preferred copy's file disappears: rebuild picks a new preferred on the next sync. The manual pin clears if that copy id is gone.
- Play count stays on the cluster when the preferred copy changes.
- Badge uses Western digits in both locales so `×3` does not become a layout surprise. Persian locale may use Persian digits if the string resource says so; the MVP `values-fa` uses Persian digits for counts and keeps `×` as the marker.
- Version sheet with one downloaded and one not: the downloaded one is preferred by rule 1 until the user pins the other. Playing the undownloaded one still streams.
- Hide is a library filter, not a queue filter. The queue keeps the copy that was queued even if it is not the preferred one.
- Search with hide on applies hide after rank (UF-06).
