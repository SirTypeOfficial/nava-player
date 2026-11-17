# ALG-07 LRC parsing and lyric sync

- Module: `:shared:metadata`
- commonMain: yes
- Phase: `LyricsText.parse` and `activeLine` ship in Phase 1 with tests. The screen and the network provider ship in Phase 3.
- Credit: timestamp parsing and blank-edge trimming are derived from GramMusic `Lyrics.parse`.

## Parse

```text
fun parse(raw, source) -> Lyrics? :
  text = raw.replace("\r\n", "\n").replace('\r', '\n')
  lines = []
  sawTime = false
  for each physical line:
    stamps, rest = takeLeadingTimestamps(line)
    words, plain = takeEnhancedWords(rest)   # may be empty
    body = plain.trim()
    if stamps is not empty:
      sawTime = true
      for t in stamps:
        lines.add(LyricLine(timeMs = t, text = body, words = words shifted by nothing))
    else:
      lines.add(LyricLine(timeMs = null, text = body, words = empty))
  if sawTime:
    lines = lines.filter { timeMs != null }     # drop [ar:] [ti:] [offset:] metadata lines
                 .sortedBy timeMs
  lines = trimBlankEdges(lines)
  if lines is empty: return null
  return Lyrics(lines, source)

fun takeLeadingTimestamps(s):
  out = []
  while s starts with '[' and contains ']':
    inner = between brackets
    ms = parseStamp(inner)
    if ms is null: break
    out.add(ms)
    s = after the bracket
  return out, s

fun parseStamp(inner) -> Long? :
  # mm:ss, mm:ss.xx, mm:ss:cs  (cs is one to three digits, not a third clock field)
  split inner on ':'
  if fewer than 2 parts: return null
  minutes = parts[0] as integer
  secField = parts[1]
  if secField contains '.':
    seconds, fraction = split once on '.'
  else if parts.size >= 3:
    seconds = parts[1]
    fraction = parts[2]
  else:
    seconds = secField
    fraction = null
  if minutes or seconds do not parse: return null
  ms = minutes * 60_000 + seconds * 1000
  if fraction digits exist:
    ms += round(fractionValue / 10^(digits) * 1000)
  return ms

fun trimBlankEdges(lines):
  drop leading and trailing lines whose text is blank
  keep blank lines in the middle
```

A line with several timestamps becomes several `LyricLine`s with the same text (repeated chorus).

Enhanced LRC puts word times inside the text: `word <mm:ss.xx> next`. `takeEnhancedWords` reads those, builds `LyricWord` in order, and the plain text is the words joined by single spaces. If there are no `<` stamps, `words` is empty and the plain text is the remainder. Word stamps use `parseStamp`.

`[offset:+500]` lines are metadata and disappear in the synced filter. The per-copy offset the user sets in the UI is stored separately and is not parsed from the file in MVP. If we need the file offset later, a Phase 3 addition can read it before the filter. Do not apply it inside `parse`, so tests of the file and the user offset stay independent.

## Sync

```text
fun activeLine(lyrics, positionMs, offsetMs) -> index or -1:
  if not lyrics.isSynced: return -1
  t = positionMs + offsetMs
  result = -1
  for i, line in lyrics.lines with timeMs != null, already sorted:
    if line.timeMs <= t: result = i
    else break
  return result
```

`isRtl` is true when the first letter in the first five non-blank lines is in Hebrew, Arabic, or the Arabic supplement ranges (U+0590 through U+08FF). Persian letters sit in that range. The UI uses this for the lyrics column only.

## Resolver order (Phase 3)

Same spine as GramMusic's resolver, in commonMain:

1. Memory hit.
2. In-flight map, so two callers share one load.
3. Recorded miss returns null without touching disk, when the provider reports a genuine miss.
4. Disk hit promotes to memory.
5. Provider. `null` records a miss. A thrown error records nothing.
6. Logout `clear()` cancels in-flight work and drops memory and disk.

Provider order for lyrics: sidecar `.lrc`, then embedded tags, then LRCLIB only when Settings is Offline + online and the offline read found nothing. A file lyric always wins over a cached online lyric. Offline only makes no request.

LRCLIB request: `GET https://lrclib.net/api/get?track_name&artist_name&album_name&duration` with duration in seconds, rounded. Header `User-Agent: Nava/<versionName> (https://github.com/SirTypeOfficial/nava-player)`. Timeout 8 seconds. A 404 may try `/api/search` once and keep the hit within 3 seconds. `syncedLyrics`, then `plainLyrics`. `instrumental` shows Instrumental. Send no account id and no audio file. A miss is cached for 7 days. A network failure is not cached.

## Complexity

Parse is O(n) in the text length. `activeLine` is O(L) and L is a few hundred lines. Binary search is optional and not required. Resolver lookup is O(1) expected plus one disk read.

## Test cases

| # | Input | Expected |
|---|---|---|
| 1 | `[01:02.03]Hello` | one line, timeMs 62030, text Hello |
| 2 | `[01:02:03]Hello` | 62030 ms, the third field is a fraction of 2 digits? `03` means 3 hundredths if 2 digits? Spec: fraction `03` is 0.03 seconds = 30 ms, so 62030. Two digits means divide by 100. Three digits `030` means 30 ms as well (30/1000 seconds). General rule: value / 10^digits * 1000 ms |
| 3 | `[00:01.00][00:40.00]Chorus` | two lines, times 1000 and 40000, text Chorus, sorted |
| 4 | `[ar:Someone]\n[00:01.00]Hi` | only the Hi line |
| 5 | plain text without stamps | lines kept, isSynced false, blank edges removed, a blank line in the middle kept |
| 6 | only blank lines | null |
| 7 | `\r\n` | same as `\n` |
| 8 | enhanced `Hello <00:01.00> world <00:02.00>` | plain text `Hello world`, two words with those times |
| 9 | activeLine at 1500 with lines at 1000 and 2000, offset 0 | index of 1000 |
| 10 | offsetMs -600 at position 1500 | the 1000 line is no longer active if 1500-600 &lt; 1000, so the previous line or -1 |
| 11 | first letters Persian | isRtl true |
| 12 | first letters Latin | isRtl false |
| 13 | empty raw | null |

Row 2's expected milliseconds must be computed in the test from the rule, and the test names the digits so a future edit cannot "fix" the parser by changing the test to match a bug. For `[01:02:03]`, minutes 1, seconds 2, fraction digits `03` → 30 ms, total 62030.
