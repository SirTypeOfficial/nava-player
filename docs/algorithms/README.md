# Algorithms

These functions are the behavior. UI tickets call them. They do not reimplement them.

All of the functions here live in `commonMain` unless a row says the driver is Android.

| ID | Algorithm | Module | First phase that must ship the code |
|---|---|---|---|
| ALG-01 | [Duplicate detection](duplicate-detection.md) | `:shared:dedup` | Phase 1 |
| ALG-02 | [Telegram metadata](telegram-metadata.md) | `:shared:metadata` | Phase 1 |
| ALG-03 | [Library merge](library-merge.md) | `:shared:library` | Phase 1 |
| ALG-04 | [Download scheduler and cache eviction](download-scheduler.md) | `:shared:download` | Phase 1 (playback lane). Bulk UI is Phase 3 |
| ALG-05 | [Playback queue](playback-queue.md) | `:shared:player:api` | Phase 1 |
| ALG-06 | [Sleep timer](sleep-timer.md) | `:shared:player:api` | Phase 2 |
| ALG-07 | [Lyrics parse and sync](lyrics.md) | `:shared:metadata` | Parser in Phase 1. Screen in Phase 3 |
| ALG-08 | [Smart playlists](smart-playlists.md) | `:shared:playlists` | Phase 3 |
| ALG-09 | [Search ranking](search-ranking.md) | `:shared:library` | Phase 1 |

`TextFold.fold` is defined in ALG-09 and used by ALG-01, ALG-02, and ALG-03. One implementation.

Portions of ALG-04, ALG-05, ALG-07, and ALG-09 follow GramMusic for iOS from commit `8eb5080` onward (download scheduler, queue zones, LRC parse, search fold and rank). The Kotlin files that contain those ports carry the third SPDX credit line from the handbook.
