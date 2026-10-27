# ALG-08 Smart playlist rules

- Module: `:shared:playlists`
- commonMain: yes
- Phase: Phase 3. The types can be added when the first smart-playlist ticket starts. Do not add them in Phase 1.

Favorites and ordinary playlists do not use this engine. Auto playlists (most played, recently added, never played, forgotten, downloaded) are built-in rule documents, not special code paths.

## Document

```kotlin
data class SmartRules(
    val match: Match,
    val predicates: List<Predicate>,
    val sort: SmartSort,
    val limit: Int?,
)

enum class Match { All, Any }

sealed interface Predicate {
    data class SourceIs(val kind: SourceKind) : Predicate
    data class ChatIs(val chatId: Long) : Predicate
    data class ArtistIs(val artistId: ArtistId) : Predicate
    data class AlbumIs(val albumId: AlbumId) : Predicate
    data class GenreIs(val genre: String) : Predicate
    data class YearIn(val from: Int?, val to: Int?) : Predicate
    data class PlayCountAtLeast(val n: Int) : Predicate
    data class PlayCountAtMost(val n: Int) : Predicate
    data class LastPlayedWithinDays(val days: Int) : Predicate
    data class LastPlayedBeforeDays(val days: Int) : Predicate
    data class NeverPlayed(val unused: Boolean = true) : Predicate
    data class AddedWithinDays(val days: Int) : Predicate
    data class DurationAtLeastMs(val ms: Long) : Predicate
    data class IsFavorite(val unused: Boolean = true) : Predicate
    data class IsDownloaded(val unused: Boolean = true) : Predicate
    data class IsLossless(val unused: Boolean = true) : Predicate
}

enum class SmartSort { Title, RecentlyAdded, RecentlyPlayed, PlayCount, Manual }
```

`limit` null means no cap. The UI caps the editor at 500. Evaluation caps at 1000 even if the document says more, so a bad file cannot request a million rows.

Genre and year need tag fields. Those columns arrive with the Phase 3 tag ticket. Until then those predicates evaluate false.

## Evaluation

```text
fun evaluate(rules, copies, stats, favorites, nowEpochMs):
  matched = copies.filter { copy ->
    results = rules.predicates.map { test(it, copy, stats, favorites, now) }
    if rules.match is All: results.all { it } else results.any { it }
  }
  # one row per cluster: keep the preferred copy if present, else the first copy
  collapsed = collapseToCluster(matched)
  sorted = sort(collapsed, rules.sort, stats)
  return sorted.take(rules.limit ?: 1000)

fun test LastPlayedWithinDays:
  stats.lastPlayedAt != null and now - lastPlayed <= days * 86_400_000

fun test LastPlayedBeforeDays:
  lastPlayed != null and now - lastPlayed >= days * 86_400_000

fun test NeverPlayed:
  playCount == 0

fun test IsDownloaded:
  source is not Telegram, or telegram downloaded flag is true
```

Empty predicate list matches everything for `All` and nothing for `Any`.

## Built-in documents

| Name | Rules |
|---|---|
| Most played | `PlayCountAtLeast(1)`, sort `PlayCount`, limit 100 |
| Recently added | `AddedWithinDays(30)`, sort `RecentlyAdded`, limit 100 |
| Never played | `NeverPlayed`, sort `Title`, limit 200 |
| Forgotten | `All` of `PlayCountAtLeast(3)` and `LastPlayedBeforeDays(90)`, sort `LastPlayed` ascending (add `SmartSort.LeastRecentlyPlayed` when implementing this row), limit 100 |
| Downloaded | `IsDownloaded`, sort `Title`, limit null |

Forgotten needs `LeastRecentlyPlayed`. Add that enum value in the Phase 3 ticket. It is part of this spec.

These five are `PlaylistKind.Smart` rows created at database migration v2, not in v1.

## Complexity

O(n · p) for n copies and p predicates, then O(n log n) sort. Run when the playlist screen opens and when stats change, on `Default`. Do not recompute on every playback tick. Recompute after `listened` is fine.

## Test cases

| # | Rules | Library | Expected |
|---|---|---|---|
| 1 | All of SourceIs Telegram and IsLossless | one telegram FLAC, one local FLAC, one telegram MP3 | only the telegram FLAC |
| 2 | Any of those | the same | both FLACs |
| 3 | NeverPlayed | one with playCount 0, one with 2 | the zero |
| 4 | PlayCountAtLeast 3 and LastPlayedBeforeDays 90, now fixed | playCount 3 last played 100 days ago, and playCount 3 last played yesterday | only the 100-day one |
| 5 | AddedWithinDays 30 | added 31 days ago | excluded |
| 6 | limit 1, sort PlayCount | two matches, counts 5 and 1 | the count 5 row |
| 7 | two copies in one cluster both match | | one row, the preferred copy |
| 8 | empty predicates, match All | three copies | three, subject to the cap |
| 9 | empty predicates, match Any | three copies | zero |
| 10 | IsFavorite | one hearted cluster | that preferred copy |
| 11 | ChatIs 5 | copies from chat 5 and 6 | chat 5 only |
| 12 | DurationAtLeastMs 60_000 | 59 s and 60 s | only 60 s |

Times in tests are injected. `System.currentTimeMillis()` is not called inside `evaluate`.
