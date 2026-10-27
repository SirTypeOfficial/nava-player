# ADR-0009: Duplicate hide policy and preferred copy

- Status: Proposed
- Date: 2026-10-27
- Deciders: default for PLAN section 13 question 4 and section 4.3

## Context

PLAN defines five duplicate levels and a preferred-copy order, then asks two things: is "local first, then higher bitrate" the right default, and should L3 (normalized title + artist + duration) hide automatically or only suggest?

False positives are the dangerous case. A live recording and the studio recording often share a title and a close duration. PLAN's risk note says L1–L3 may hide automatically and L4–L5 only suggest, with permanent "not duplicates" exceptions and version keywords blocking a merge.

Hiding by default would make tracks disappear on first scan, before the user has learned the feature.

## Decision

- **L1** (same `remoteUniqueId`) and **L2** (same size and fast hash) always create an edge.
- **L3** creates an edge only when the normalized title and artist match, duration differs by at most `durationToleranceMs` (default 2000), and the version-keyword sets do not conflict. Keywords and the normalizer are specified in `docs/algorithms/duplicate-detection.md`.
- **L4** and **L5** never hide automatically. They appear as suggestions on the Phase 3 review screen.
- The hide toggle defaults to **off**. A one-time, dismissible hint appears after the first cluster exists.
- When the toggle is on, the library shows the preferred copy and a `×N` badge. Long-press opens the version picker (MVP). The full review screen is Phase 3.
- Preferred-copy order, top to bottom, user-reorderable later (Phase 3 UI; the data shape exists now):
  1. Local file, or a Telegram file that is fully downloaded, over a Telegram file that is not downloaded.
  2. Lossless over lossy.
  3. Higher bitrate.
  4. Richer tags (artwork, album, artist, lyrics present).
  5. Higher user priority of the chat or folder.
  6. Older message or file time. A setting flips this to newest. Default is older.
- Tie-break is the lexicographic `CopyId` so tests are stable.
- A manual pin beats the rules until the user clears it.
- "Not duplicates" stores a forbidden pair and recomputes. It does not delete copies.
- Play count is stored on the cluster.

The default order **is** "local (or already downloaded) first, then lossless, then bitrate", which answers the plan's question with the fuller rule list from section 4.3.

## Options considered

1. **L3 auto-hides with version blockers (chosen).** Matches the plan's risk mitigation and still catches Persian spelling variants.
2. **L3 suggests only.** Fewer false hides, and the MVP toggle would barely do anything on libraries that are not exact file forwards.
3. **Hide toggle defaults on.** Surprising data loss from the user's point of view. Rejected.

## Consequences

- The engine is pure and covered by the test table in the algorithm spec.
- UI must not invent a second hide rule.
- Reverse the L3 auto-hide choice before P1-12. After clusters are persisted, changing the rule requires a rebuild, which is safe, but user pins must be kept. The rebuild algorithm already keeps pins.

## Confirmation

The product owner confirms or rejects this ADR. Silence means implement it.
