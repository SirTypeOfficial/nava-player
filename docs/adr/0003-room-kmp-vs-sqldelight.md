# ADR-0003: Room KMP as the database

- Status: Proposed
- Date: 2026-10-27
- Deciders: default from `docs/PLAN.md` section 2.1, pending the Phase 0 spike and product-owner confirmation

## Context

The library needs a shared database: copies, clusters, artists, albums, playlists, queue snapshot, and full-text search. PLAN names Room KMP with `BundledSQLiteDriver` as the preference and SQLDelight as the alternative, and it asks for a Phase 0 spike on FTS and duplicate queries.

Room is the API Android developers already know. SQLDelight is SQL-first and has been multiplatform longer. Both can express the schema in `docs/architecture/persistence.md`.

## Decision

Use **Room KMP** with the bundled SQLite driver so Android and iOS run the same SQLite build.

- Entities and DAOs match the v1 schema in `docs/architecture/persistence.md`. No extra tables.
- The Phase 0 spike (ticket P0-10) must prove, on the bundled driver:
  - an FTS table (FTS4 or FTS5, whichever the bundled SQLite actually compiles) can index folded title, artist, and album and return `CopyId`s
  - the duplicate lookup queries (by `remoteUniqueId`, by `(sizeBytes, fastHash)`, by folded title + artist) use indexes
- If that spike fails, stop and update this ADR to SQLDelight before any feature ticket writes a DAO. Do not keep both.
- Schema changes ship as Room migrations with a test that migrates from the previous version. Destructive migration is allowed only in debug builds before the first public APK.

## Options considered

1. **Room KMP (chosen, pending spike).** Familiar annotations, official KMP support, bundled driver avoids OEM SQLite differences.
2. **SQLDelight.** Stronger SQL review and mature KMP. A second query language for no product gain if Room's FTS works.
3. **SQLDelight on iOS and Room on Android.** Two schemas. Rejected.

## Consequences

- DAOs stay in `:shared:database`. Feature modules see repository interfaces, not DAOs.
- Queries that must be fast are named in the persistence doc and covered by the spike or by a DAO test with a few thousand rows.
- Reverse this decision only as the conclusion of P0-10. Later reversal is a migration project.

## Confirmation

P0-10 either keeps this ADR Proposed/Accepted or replaces the decision. The product owner can reject Room before P0-10.
