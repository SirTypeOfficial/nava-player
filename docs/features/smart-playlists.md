# Smart playlists

Milestone: 0.6.0. Built-in lists only. Custom rule documents from `docs/algorithms/smart-playlists.md` (ALG-08) can wait. These five lists are the 0.6 set.

## Purpose

Show five automatic collections that stay up to date from play history, library dates, and favorites. They are not user-edited playlists.

## Screens

- Playlists list: the five rows are pinned above user playlists
- Detail for each list, with the same row actions as a normal playlist (play, play next, add to queue, favorite)
- Home sections in 0.7 read the same queries

## User flows

1. Open Playlists. The built-in rows are always present, including when they are empty.
2. Open a row. The detail lists matching clusters, newest or most-played first as specified below.
3. Play, play next, and add to queue use the visible order as context.
4. The user cannot rename, reorder, or delete a built-in list. The empty state explains how the list fills.
5. A new play, a new library row, or a favorite toggle updates the lists on the next read. No manual refresh is required.

## Membership

Counts and dates are per cluster (see `docs/features/playlists.md`).

| List | Include | Order | Limit |
|---|---|---|---|
| Recently played | `lastPlayed` is set | last played, newest first | 100 |
| Most played | play count at least 1 | play count descending, then last played | 100 |
| Recently added | in the library | date added, newest first | 100 |
| Favorites | favorite cluster | date favorited, newest first | none |
| Never played | play count is 0 | date added, newest first | 100 |

## Edge cases

- A track played and then removed from the library disappears from Recently played and Most played.
- Hide-duplicates on: one row per cluster. Hide-duplicates off: still one row per cluster in these lists (stats are on the cluster).
- Never played includes new scans. It excludes favorites that have been played.
- Favorites that have never been played appear in both Favorites and Never played.
- The 100-row cap hides the rest. It does not delete history.
- Telegram logout removes Telegram-only clusters from these lists and keeps local clusters.

## Acceptance criteria

- Each list's query matches the table, including the cap and the sort tie-break.
- User playlists are a separate table. Creating one does not change built-in membership.
- Empty copy for each list exists in English and Persian.
- Built-in rows have no delete or rename action.

## Tests

- `SmartPlaylistQueryTest` with a fixed clock: one row in each bucket, a played favorite, a never-played favorite, a 101st recent add that is excluded, and a cluster hidden by logout.
- A repository test that a manual playlist reorder does not change Recently added order.
