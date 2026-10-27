# ALG-01 Duplicate detection

- Module: `:shared:dedup`
- commonMain: yes
- Phase: Phase 1 for L1–L3, hide, and preferred copy. L4 is Phase 3 and only suggests. L5 is post-1.0 and only suggests.
- Policy: ADR-0009

The engine is a pure function `rebuild(input) -> result`. It does not read the database.

## Levels

| Level | Edge when | Hides when the toggle is on |
|---|---|---|
| L1 | `remoteUniqueId` equal and non-empty | yes |
| L2 | `sizeBytes` equal and &gt; 0, and `fastHash` equal and non-null | yes |
| L3 | same L3 key and duration within tolerance and version keywords do not conflict | yes |
| L4 | fuzzy title, Phase 3, suggestion only | no, until the user confirms, which writes a Manual edge |
| L5 | Chromaprint, post-1.0, suggestion only | no, until the user confirms |

## Fast hash

```text
fun fastHash(sizeBytes, head, tail) -> 16 lowercase hex chars
  payload = head concatenated with tail concatenated with
            the 8-byte big-endian encoding of sizeBytes
  return xxHash64(payload, seed = 0) as 16 lowercase hex digits
```

The caller reads at most 65536 bytes from the start and 65536 from the end. If the file is shorter than 131072 bytes, `head` is the whole file and `tail` is empty. xxHash64 of an empty payload with seed 0 is `ef46db3751d8e999`. That vector is a required test of the hash helper itself.

Telegram files are hashed only when those byte ranges are already on disk. The engine treats a null hash as "no L2 edge", not as a match.

## L3 key

```text
VERSION = { remix, live, acoustic, instrumental, karaoke, demo, radio,
            edit, extended, club, piano, cover, sped, slow, nightcore,
            reverb, 8d, vip, bootleg, mashup, unplugged, orchestral }

NOISE = { official, audio, video, lyric, lyrics, visualizer, hd, hq,
          4k, topic, prod }

fun l3Key(copy):
  rawTitle = copy.title if not blank else (copy.fileName without extension)
  tokens = TextFold.tokens(rawTitle)
  while tokens starts with a token that is all digits of length 1 to 3:
    drop it
  keywords = set of tokens that are in VERSION
  core = tokens that are not in VERSION and not in NOISE
  artistTokens = TextFold.tokens(copy.artists.join(" "))
  artistTokens = removeFeat(artistTokens)   # drop feat, ft, featuring and the tokens after them
  return (core.join(" "), keywords, artistTokens.join(" "))

fun l3Compatible(a, b, toleranceMs):
  if a.durationMs == 0 or b.durationMs == 0: return false
  if abs(a.durationMs - b.durationMs) > toleranceMs: return false
  ka, kb = l3Key(a), l3Key(b)
  if ka.core is empty or ka.core != kb.core: return false
  if ka.keywords != kb.keywords: return false
  if ka.artist is empty and kb.artist is empty:
    if ka.core.length < 4: return false
    if ka.core matches "^track \\d+$" or "^audio \\d+$": return false
  else if ka.artist != kb.artist:
    return false
  return true
```

`removeFeat` drops the token `feat`, `ft`, or `featuring` and every token after it. A leading artist is kept.

## Indexes, not a full cartesian product

```text
fun edges(copies, forbidden, toleranceMs):
  out = []
  group by remoteUniqueId where id is non-empty:
    link every pair in the group at L1
  group by (sizeBytes, fastHash) where both are present:
    link every pair at L2
  group by (artistCore, titleCore) from l3Key:
    for each pair in the bucket:
      if l3Compatible: link at L3
  drop any edge whose unordered pair is in forbidden
  drop L4 and L5 from this function
  return out
```

Pair emission inside a bucket is O(b²). Buckets are the same recording, so b is small. A bucket larger than 50 copies still gets edges, and the test fixture includes one bucket of 6.

## Clusters

```text
fun rebuild(input):
  e = edges(...)
  e = disconnectForbidden(e, input.forbiddenPairs)
  components = unionFind(e)          # only copies that appear in at least one edge
  clusters = []
  for component in components:
    id = reuseId(component, input.previousClusterByCopy) or new ClusterId
    pinned = input.manualPreferred[id]
    if pinned is not in the component: pinned = null
    winner = preferred(members, input.rules, pinned)
    level = strongest edge inside the component  # L1 > L2 > L3 > Manual
    clusters.add(...)
  return DedupResult(clusters, e)

fun reuseId(component, previous):
  votes = count of previous cluster ids among members
  winner = the id with the most votes, ties broken by lexicographic id
  if winner's votes * 2 >= component.size: return winner
  return null
```

`disconnectForbidden`: while any forbidden pair sits in the same component, delete the weakest edge on one path between them (L3 before L2 before L1; ties break by lexicographic pair). Then recompute. This terminates because each loop deletes an edge. Two copies the user marked as different never share a cluster, even if a third copy linked them.

Singletons are not clusters. Their `clusterId` is null.

## Preferred copy

Compare two members. The first rule that disagrees decides. `rules.order` defaults to:

1. `LocalOrDownloadedFirst` — `downloadedOrLocal` true wins
2. `LosslessFirst` — `lossless` true wins
3. `HigherBitrate` — higher `bitrateBps` wins. Null bitrate loses to any non-null. Both null ties
4. `RicherTags` — higher `tagScore` wins
5. `HigherSourcePriority` — higher `priorityRank` wins
6. `OlderFirst` — smaller `timeEpochMs` wins, unless `preferNewestOnTie` is true, in which case the larger time wins

If every rule ties, the lexicographically smaller `CopyId` wins. A non-null `pinned` id that is still a member wins immediately and `manualPreferred` on the cluster is true.

`tagScore` is computed by the repository before the call: +4 artwork, +2 non-empty album, +2 non-empty artist, +1 embedded or sidecar lyrics.

## Hide

```text
fun applyHide(rows, mode, preferredByCluster):
  if mode is ShowAll: return rows
  out = []
  for row in rows:
    id = row.copy.clusterId
    if id is null or preferredByCluster[id] == row.copy.id:
      out.add(row)
  return out
```

Order stays. The badge uses `clusterSize`, which the repository sets to the member count even on the preferred row.

## Complexity

Let n be the copy count and e the edge count. Index build is O(n). Edge emission is O(n + sum of squares of bucket sizes). Union-find is O(e α(n)). Preferred is O(n · r) for r rules (r ≤ 6). A 20_000-copy library must finish on `Dispatchers.Default` without allocating an n×n matrix.

## Test cases

| # | Fixture | Expected |
|---|---|---|
| 1 | Two telegram copies, same `remoteUniqueId`, different chats | One L1 cluster, two members |
| 2 | Same size and same fast hash, different titles | One L2 cluster |
| 3 | Titles `هندونه` and the Arabic-yeh form, same artist, duration 180000 and 181000 | One L3 cluster |
| 4 | Same title and artist, durations 180000 and 183000, tolerance 2000 | No edge |
| 5 | "Song" and "Song (Remix)", same artist and duration | No L3 edge |
| 6 | "Song (Live)" and "Song (Live)", same artist and duration | L3 edge, keyword sets both `{live}` |
| 7 | Both artists empty, title "Hi", same duration | No edge, core shorter than 4 |
| 8 | Both artists empty, title "Track 01" | No edge |
| 9 | Local FLAC not lossless flag false, MP3 higher bitrate, local `downloadedOrLocal` true | Local wins on rule 1 |
| 10 | Both local, one lossless 700 kbps, one MP3 320 kbps | Lossless wins on rule 2 even though the compare is not "higher bitrate first" |
| 11 | Equal rules, copy ids `b` and `a` | `a` wins |
| 12 | User pin on the loser of the rules | Pin wins and `manualPreferred` is true |
| 13 | Forbidden pair that also shares `remoteUniqueId` | No cluster contains both |
| 14 | A–B L1, B–C L3, forbidden A–C | A and C are not in the same cluster. The test asserts the forbidden pair, not which edge was dropped, except that a remaining edge still clusters the pair it links if that does not reconnect the forbidden pair |
| 15 | Hide on, cluster of 3 | `applyHide` returns the preferred row only, input order otherwise preserved |
| 16 | Hide off | All rows returned |
| 17 | Rebuild twice with the same members | `ClusterId` is reused |
| 18 | Majority of an old cluster replaced | A new id is issued |
| 19 | fastHash(0, empty, empty) | `ef46db3751d8e999` |
| 20 | ZWNJ inside the artist name | Same L3 key as the name without ZWNJ |

L4 is not implemented in Phase 1. The Phase 3 ticket adds suggestions with Jaro-Winkler ≥ 0.92 on the folded title, same artist key, duration within tolerance, and no automatic edge. Those tests live in that ticket, not in the Phase 1 suite, except a test that L4 candidates are absent from `rebuild` edges.
