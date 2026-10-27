# ALG-09 Search ranking and text fold

- Module: `:shared:library` for rank, `:shared:model` for `TextFold` so dedup and metadata can use it without a library dependency. If that creates a cycle, put `TextFold` in `:shared:model`.
- commonMain: yes
- Phase: Phase 1
- Credit: fold, token AND, and the score weights are derived from GramMusic `AudioSearch`.

## Fold

`TextFold.fold(input: String): String`

```text
unify each character:
  ي ى ئ           -> ی
  ك               -> ک
  أ إ آ ٱ         -> ا
  ة               -> ه
  ؤ               -> و
  U+200C U+200D U+200E U+200F -> space
  ٠۰ -> 0, ١۱ -> 1, ٢۲ -> 2, ٣۳ -> 3, ٤۴ -> 4
  ٥۵ -> 5, ٦۶ -> 6, ٧۷ -> 7, ٨۸ -> 8, ٩۹ -> 9
  anything else stays

apply Unicode NFKD
drop code points whose general category is Mn
lowercase with Locale.ROOT
replace every code point that is not a letter (L*) or number (N*) with a space
collapse runs of spaces and trim
```

`TextFold.tokens(input)` is `fold(input).split(' ')` with empties removed.

This fold is the only case-folding used for search, dedup, and artist keys. Do not call `lowercase()` with the device locale.

## Rank

```text
fun rank(copies, query, limit = 100):
  toks = tokens(query)
  foldedQuery = fold(query)
  rows = dedupeByRemoteUniqueId(copies)   # see below
  if toks is empty: return rows.take(limit)
  scored = []
  for copy in rows:
    s = score(copy, toks, foldedQuery)
    if s != null: scored.add(copy, s)
  sort scored by score desc, then messageEpochSec desc, then display title asc
  return scored.take(limit)

fun score(copy, toks, foldedQuery):
  title = fold(copy.title if not blank else copy.fileName else "")
  artist = fold(copy.artists.joinToString(" "))
  album = fold(copy.album or "")
  file = fold(copy.fileName or "")
  total = 0
  for token in toks:
    best = max of
      fieldScore(title, token) * 3
      fieldScore(artist, token) * 2
      fieldScore(album, token) * 2
      fieldScore(file, token) * 1
    if best is null: return null          # AND semantics
    total += best
  if title == foldedQuery: total += 1000
  else if title starts with foldedQuery: total += 400
  if artist == foldedQuery: total += 300
  else if artist starts with foldedQuery: total += 120
  return total

fun fieldScore(field, token):
  if field is empty: return null
  if field == token: return 100
  if field starts with token: return 60
  if field does not contain token: return null
  if field contains " " + token: return 40
  return 20
```

Album weight is an extension beyond GramMusic, which had no album field. Title, artist, and file weights match.

`dedupeByRemoteUniqueId` keeps the first row in input order and replaces it when a later row with the same non-empty `remoteUniqueId` has a higher richness: +8 if it has a chat and message id, +4 if it has artwork, +2 if the title is non-empty, +1 if the artist is non-empty, +1 if mime is non-empty. Local copies have an empty remote id and never collapse here. Duplicate hiding is a separate step (ALG-01 `applyHide`) after rank.

## Complexity

Fold is O(n) in string length. Rank is O(n · t · f) for n copies, t tokens, and a constant number of fields. Sort is O(k log k) for k matches. The library screen does not call rank on every keystroke against a network. It ranks the in-memory page or an FTS candidate list. FTS may prefilter; rank still decides the order. Do not display FTS order raw.

## Test cases

| # | Input | Expected |
|---|---|---|
| 1 | fold("Beyoncé") | `beyonce` |
| 2 | fold("هندونه") and fold of the same word with Arabic yeh `ي` and Arabic kaf where relevant | identical strings |
| 3 | fold("a\u200Cb") | `a b` |
| 4 | fold("۱۲۳") | `123` |
| 5 | tokens("  Daft   Lucky ") | `["daft", "lucky"]` |
| 6 | query "daft lucky", tracks "Get Lucky" by "Daft Punk" and "Daft Punk Essentials" | only tracks that contain both tokens; "Get Lucky" / "Daft Punk" scores above a title that merely contains "daft" |
| 7 | query "get lucky" exact title vs a longer title that starts with those words | exact title scores higher because of the +1000 bonus |
| 8 | two copies, same remoteUniqueId, one with empty title | the one with the title survives dedupe |
| 9 | query "" | first `limit` rows, no filtering |
| 10 | query "!!!" | tokens empty after fold, same as empty query |
| 11 | Persian query against an Arabic-yeh title | match |
| 12 | album "Discovery" query "discovery" | field participates; a track with empty title and album Discovery still matches |

Tests construct `DedupCopy` or a small `Searchable` data class. They do not open Room.
