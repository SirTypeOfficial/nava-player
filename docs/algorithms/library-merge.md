# ALG-03 Library merge of artists and albums

- Module: `:shared:library`
- commonMain: yes
- Phase: Phase 1

Copies stay copies. This algorithm assigns artist ids and album ids so the Artists and Albums tabs collapse spelling variants.

## Artist key

```text
fun artistKey(name):
  tokens = TextFold.tokens(name)
  tokens = drop feat/ft/featuring and everything after, same rule as ALG-01
  return tokens.join(" ")
```

Empty key means "Unknown artist". All empty keys share one artist row whose display name is the localized unknown string, but the stored display name in the database is the English key `Unknown artist` and the UI replaces it with the string resource when it matches. That keeps the row stable across locales.

## Alias

`artist_alias.alias_key` maps a key to an `ArtistId`. The first time a key is seen, create an artist whose id is `ar:` + the first 16 hex chars of SHA-256 of the key, display name is the first raw spelling we observed, sort key is the folded key.

A Phase 3 "these artists are the same" action inserts another alias row pointing at the chosen id and rewrites `copy_artist`. MVP has no UI for that. The table exists so the function already consults it:

```text
fun artistId(name, aliases):
  key = artistKey(name)
  if key in aliases: return aliases[key]
  return defaultId(key)
```

## Album key

```text
NOISE_ALBUM = { remaster, remastered, remastered-version is already tokens,
                deluxe, edition, version, expanded, anniversary,
                official, audio, video }

fun albumKey(albumName, primaryArtistKey):
  if albumName is null or blank: return null    # single, no album row
  tokens = TextFold.tokens(albumName)
  tokens = tokens.filter { it not in NOISE_ALBUM }
  if tokens is empty: tokens = TextFold.tokens(albumName)  # do not erase the whole name
  return primaryArtistKey + "|" + tokens.join(" ")
```

Album id is `al:` + first 16 hex chars of SHA-256 of the album key. Two artists never share an album id. A null album key means `copy_album` has no row.

Year is the maximum year seen among members that have one, at ingest time. MVP may leave year null when the tag reader has no year.

## Track order inside an album

```text
sort by disc ascending (missing disc = 1)
then track_number ascending (missing numbers sort after numbered tracks)
then, for rows with no track number, telegram messageEpochSec ascending
then CopyId ascending
```

Local tags supply disc and track number. Telegram copies leave them null in MVP.

## Ingest

```text
fun ingest(copy, metadata, tags):
  artists = metadata.artists if non-empty else split(tags.artist)
  if tags.albumArtist is non-empty: primary = tags.albumArtist
  else primary = artists.first()
  write copy_artist rows in order
  album name = tags.album if non-empty else metadata.album
  if albumKey(album name, artistKey(primary)) != null:
    write copy_album
```

Re-ingest of the same `CopyId` updates fields and does not create a second copy. Artist display name updates only when the existing display name is empty or equals the unknown placeholder. Do not churn a name the user will later pin.

## Multi-artist

`splitArtistField` from ALG-02 is the splitter for tag artist strings too. The first artist is primary when `albumArtist` is empty.

## Complexity

O(n) per sync batch plus one SHA-256 per distinct key. Keys are short.

## Test cases

| # | Input | Expected |
|---|---|---|
| 1 | Artists `همایون` and the same spelling with Arabic yeh | One artist id |
| 2 | `A feat. B` and `A` | One primary artist id for A. B is a second artist on that copy only |
| 3 | Albums `Colorblind (Remastered)` and `Colorblind`, same artist | One album id |
| 4 | Same album title, different artist keys | Two album ids |
| 5 | Blank album | No `copy_album` row |
| 6 | Tracks numbered 2, 1, and an unnumbered telegram message | Order is 1, 2, then the telegram track |
| 7 | Two unnumbered telegram tracks, message times 10 and 20 | Time 10 first |
| 8 | Alias map sends key `a` to an existing id | The copy uses that id and does not create a second artist |
| 9 | Re-ingest the same CopyId with a better title | One row, title updated |
| 10 | `albumArtist` set, `artist` is a guest | Album groups under albumArtist |

SHA-256 is JVM `java.security` only in tests via a `commonMain` implementation. Use a small public-domain SHA-256 in common code or `kotlinx-io` plus a checked multiplatform library. The test asserts the id is stable for the same key, not a specific hex literal, plus one golden hex recorded when the implementation is chosen so it cannot drift. The ticket records the golden value in the test, not in this document, after the first run.
