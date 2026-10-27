---
name: room-kmp-and-datastore
description: Persistence for Nava with Room KMP (bundled SQLite) and DataStore (Preferences/typed) in commonMain - schema, DAOs, FTS search, migrations, duplicate-detection storage, settings. Use when adding entities, queries, migrations, settings keys, or anything stored on device.
metadata:
  author: Nava contributors
  license: GPL-3.0-or-later
  inspired-by: Android Developers Room KMP & DataStore KMP guides (Apache-2.0 samples), mmiani/kotlin-kmp-claude-agent-skills kotlin-data-kmp-data-layer (Apache-2.0)
---

# Room KMP + DataStore

Versions: Room 2.8.x stable, `androidx.sqlite:sqlite-bundled` 2.7.x stable, DataStore 1.3.x, KSP matching Kotlin. Check `libs.versions.toml` first.

## Room setup (shared/data)
- `@Database(entities=[...], version=N, exportSchema=true)` in `commonMain`, `@ConstructedBy(NavaDatabaseConstructor::class)`, `expect object NavaDatabaseConstructor : RoomDatabaseConstructor<NavaDatabase>`.
- Builder per platform (androidMain `Room.databaseBuilder(ctx, NavaDatabase::class.java, name)`), then in common: `.setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(dispatchers.io).build()`.
- KSP: `add("kspAndroid", libs.room.compiler)` (+ `kspIosArm64`, `kspIosSimulatorArm64` later). `room { schemaDirectory("$projectDir/schemas") }` - commit schema JSON.
- DAOs: `suspend` for writes, `Flow<List<T>>` for observed reads. Only `@Query` with explicit columns for list screens (no `SELECT *` into heavy entities).

## Core schema (suggested)
- `track(id PK text, source enum, sourceRef text, title, artist, album, durationMs, sizeBytes, mime, addedAt, artworkKey, contentHash?, fingerprint?, isHidden, isOffline)`
- `track_fts` (FTS4 over title/artist/album) for instant search; keep in sync via `@Fts4(contentEntity = TrackEntity::class)`.
- `playlist`, `playlist_track(playlistId, trackId, position)`, `artist`, `album`, `play_event(trackId, playedAt, msPlayed)` for stats/smart playlists.
- `duplicate_group(id, canonicalTrackId)`, `duplicate_member(groupId, trackId, score)`.
- Indices on `(source, sourceRef)` unique, `artist`, `album`, `contentHash`.

## Duplicate detection (store, do not recompute in UI)
Normalized key = lowercase, strip diacritics/ZWNJ/punctuation, remove "(official)/(remastered)/feat." noise, Persian/Arabic char unification (ي→ی, ك→ک). Group when: same normalized title+artist AND |duration diff| <= 2 s; or same `contentHash` (size + first/last 64 KB hash) exactly. Pick canonical by priority: local > offline Telegram > highest bitrate > oldest. "Hide duplicates" = query filter `WHERE isHidden = 0 AND (groupId IS NULL OR trackId = canonicalTrackId)`. Pure algorithm lives in `domain` with unit tests.

## Migrations
- Every schema change: bump version + `AutoMigration(from, to)` when possible, else manual `Migration`. Test with `MigrationTestHelper` (androidTest/Robolectric) using exported schemas. Never `fallbackToDestructiveMigration()` in release.

## DataStore
- Settings: `PreferenceDataStoreFactory.createWithPath(produceFile = { path.toPath() })` in common; path from platform (`context.filesDir.resolve("nava.preferences_pb")`).
- One instance per file per process (Koin `single`). Typed wrapper `SettingsRepository` exposing `Flow<Settings>` + `suspend fun update(transform)`; keys in one `object SettingsKeys`.
- No secrets in DataStore (see `android-security-secrets`).

## Tests
- In-memory DB: `Room.inMemoryDatabaseBuilder<NavaDatabase>()...setDriver(BundledSQLiteDriver())` in JVM/Robolectric tests; DAO Flows tested with Turbine.
