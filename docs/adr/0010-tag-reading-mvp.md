# ADR-0010: Tag reading in the MVP

- Status: Proposed
- Date: 2026-10-27
- Deciders: narrowing of PLAN section 2.1's "MediaMetadataRetriever + jaudiotagger, TagLib in phase 3"

## Context

PLAN allows jaudiotagger in the MVP and TagLib (C++, LGPL/MPL) later, including on iOS. jaudiotagger is JVM-only, pulls in awkward `java.awt` use, and cannot sit in `commonMain`. Tag writing is a Phase 3 feature. The MVP needs title, artist, album, duration, track number, year, genre, artwork bytes, and a boolean "embedded lyrics exist".

`MediaMetadataRetriever` is already on Android and covers that read set for the formats ExoPlayer will play. Sidecar `cover.jpg`, `folder.jpg`, and `.lrc` cover the files it reads poorly.

## Decision

- MVP `TagReader` on Android uses `MediaMetadataRetriever` plus sidecar files. It lives in `:android:local`.
- The interface `TagReader` lives in `:shared:local` and returns the common `AudioTags` model.
- jaudiotagger is not a dependency in Phase 0 or 1.
- Tag writing arrives in Phase 3. That ticket chooses jaudiotagger or TagLib by a spike on one FLAC, one MP3, and one Opus file, then updates this ADR. The default for that future spike is TagLib if the build is already produced in CI, otherwise jaudiotagger confined to `androidMain`.
- iOS implements `TagReader` later. MVP does not add a native tag library.

## Options considered

1. **Platform retriever now (chosen).** No extra license or NDK work before the first library scan.
2. **jaudiotagger in MVP.** Better ID3 coverage, JVM-only, and it is unused until we write tags.
3. **TagLib in MVP.** Right long-term library, wrong amount of native build for the first playable APK.

## Consequences

- Some obscure tags will be empty in MVP. The metadata resolver must tolerate empty artist and title and fall back to the file name (`docs/algorithms/telegram-metadata.md` is for Telegram; local files use `docs/algorithms/library-merge.md` filename fallback).
- A file the retriever cannot open still enters the library with the filename as title and duration from the player if known, or from MediaStore's duration column.
- Reverse this decision before P1-08.

## Confirmation

The product owner confirms or rejects this ADR. Silence means implement it.
