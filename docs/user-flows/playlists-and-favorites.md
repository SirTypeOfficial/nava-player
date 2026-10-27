# UF-09 Playlists and favorites

Phase: MVP is favorites only. Custom playlists, pin, undo, and smart playlists are specified so Phase 2 does not redesign favorites.

## Flowchart

```mermaid
flowchart TD
  Heart[Tap heart]
  On{Already favorite?}
  Add[playlist favorite]
  Remove[unfavorite cluster]
  List[S17 Favorites]
  Play[Play playlist]
  Heart --> On
  On -->|no| Add --> List
  On -->|yes| Remove
  List --> Play
```

## Steps

| Step | Detail | Phase |
|---|---|---|
| 1 | Heart on a row or on Now Playing calls `favorite` or `unfavorite` | MVP |
| 2 | The heart is filled when the row's `clusterId` is in `observeFavoriteIds()`, or when the solo copy id was stored | MVP |
| 3 | Favorites screen lists those rows in the order they were added, newest at the top. Play uses that order as context | MVP |
| 4 | Bottom nav includes Favorites in MVP | MVP |
| 5 | Create playlist, rename, delete, drag reorder | Phase 2 |
| 6 | Undo snackbar after remove, 5 seconds, restores the item at the same position | Phase 2 |
| 7 | Pin sorts pinned playlists first | Phase 2 |
| 8 | Smart playlists evaluate `algorithms/smart-playlists.md` when opened, they are not a frozen copy | Phase 3 |
| 9 | M3U import and export | Phase 3 |

Favorites survive Telegram logout for items whose copy still exists. Items that pointed at a wiped Telegram copy disappear.

## Edge cases

- Hearting a hidden duplicate's preferred copy favorites the cluster. When hide is off, every visible member of that cluster shows a filled heart. Unhearting any of them clears the cluster.
- Double tap on the heart: the second tap is the opposite action. Debounce is not allowed to swallow it. The repository writes are serialized.
- Favorite from Now Playing while the queue moves to the next track: the call captured the copy id at tap time.
- Empty favorites: empty state with "Tap the heart on a song".
- Demo favorites are wiped when demo mode is turned off, same as other demo rows.
- Phase 2 undo persists across rotation and does not persist across process death. If the process dies, the remove stays.
