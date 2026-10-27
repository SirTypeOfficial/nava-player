# ALG-02 Telegram audio metadata

- Module: `:shared:metadata`
- commonMain: yes
- Phase: Phase 1

TDLib sometimes fills `audio.title` and `audio.performer`. Often the title is the file name, and the performer is empty. The caption and the file name are the fallbacks. This function does not call the network.

## Input

`ParsedTelegramAudio` from `modules.md`.

## Output

```kotlin
data class ResolvedMetadata(
    val title: String,
    val artists: List<String>,
    val album: String?,
    val from: MetadataOrigin,
)
enum class MetadataOrigin { Tdlib, FileName, Caption, Unknown }
```

## Algorithm

```text
fun resolve(msg):
  title = clean(msg.tdlibTitle)
  artist = clean(msg.tdlibPerformer)
  fileStem = stem(msg.fileName)          # drop the final extension if it is a known audio extension
  captionLine = first non-empty line of msg.caption, trimmed, max 300 chars

  if looksLikeFileName(title):
    title = ""                           # treat as missing

  if title is not empty and artist is not empty:
    return splitArtists(title, artist, Tdlib)

  parsed = parseLoose(fileStem) if fileStem is not empty else null
  if title is empty and parsed != null and parsed.title is not empty:
    title = parsed.title
    if artist is empty: artist = parsed.artist
    origin = FileName
  else if title is empty and captionLine is not empty:
    parsedCap = parseLoose(captionLine)
    title = parsedCap.title
    if artist is empty: artist = parsedCap.artist
    origin = Caption
  else:
    origin = if title is not empty or artist is not empty then Tdlib else Unknown

  if title is empty:
    title = fileStem if not empty else "Unknown title"
    origin = if fileStem is not empty then FileName else Unknown
  artists = splitArtistField(artist)
  if artists is empty: artists = ["Unknown artist"]
  return ResolvedMetadata(title, artists, album = null, origin)

fun looksLikeFileName(s):
  fold = TextFold.fold(s)
  return s contains '.' and the suffix after the last dot is mp3, flac, m4a, opus, ogg, wav, aac, or alac

fun parseLoose(s):
  t = s.trim()
  t = t.replace('_', ' ')
  t = strip leading track prefix: optional digits, optional separator in {., -, –}, optional spaces
  # separators between artist and title, first match wins
  for sep in [" - ", " – ", " — ", " –", " - "]:
    if t contains sep:
      left, right = split on the first sep
      if left is not empty and right is not empty:
        return (artist = left.trim, title = right.trim)
  return (artist = "", title = t.trim)

fun splitArtistField(s):
  if s is blank: return []
  parts = split on ';' or ' / ' or ' feat. ' or ' ft. ' or ' featuring '
  also split on ' & ' when both sides have at least 2 letters
  trim, drop empties, keep order, drop duplicates case-insensitively after fold
```

Album stays null for Telegram in MVP. Phase 3 tag overrides may set it. Do not invent an album from the chat title.

`clean` trims and returns "" for null.

Known extensions are compared on the folded suffix.

## Complexity

O(n) in the length of the title, file name, and caption. Called once per imported message.

## Test cases

| # | tdlib title | performer | file name | caption | Expected title | Expected artists | Origin |
|---|---|---|---|---|---|---|---|
| 1 | Shayad | Homayoun Shajarian | a.mp3 | | Shayad | [Homayoun Shajarian] | Tdlib |
| 2 | song.mp3 | | Artist - Real Title.mp3 | | Real Title | [Artist] | FileName |
| 3 | | | 01 - Artist - Title.flac | | Title | [Artist] | FileName |
| 4 | | | Title.opus | | Title | [Unknown artist] | FileName |
| 5 | | | | First line artist - caption title | caption title | [First line artist] | Caption |
| 6 | Artist – Title | | | | Title | [Artist] | Tdlib, because the title field itself contains the dash and the performer is empty, so parseLoose runs on the title when performer is empty. Implement parseLoose on the tdlib title in that case before falling through to the file name |
| 7 | Hello_World | | | | Hello World only if we replace underscores in tdlib titles too. Do that inside `clean` for the title when it contains `_` and no spaces | [Unknown artist] | Tdlib |
| 8 | Song | A feat. B | | | Song | [A, B] | Tdlib |
| 9 | Song | A & B | | | Song | [A, B] | Tdlib |
| 10 | Song | A&B | | | Song | [A&B] as a single artist, because the separator is ` & ` with spaces | Tdlib |
| 11 | | | | | Unknown title | [Unknown artist] | Unknown |
| 12 | Song | Artist | | a caption | Song | [Artist] | Tdlib, caption ignored |

Row 6 is normative: if the performer is empty and the title contains a separator, `parseLoose` runs on the title. Row 7 is normative: underscores become spaces only when the string has an underscore and no space.

Captions longer than 300 characters are truncated before parse. Later lines are ignored.
