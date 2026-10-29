# Persistence

Room KMP with `BundledSQLiteDriver` (ADR-0003). Settings that are a single small document live in DataStore Preferences, not in Room. Secrets live in `SecureStore`, not in either.

Schema **v1** is what Phase 1 creates. Later tables are listed so a ticket does not invent a conflicting shape, and they are not created early.

## ER diagram (full product)

Phase 3 tables are included so the relationships stay stable. v1 tables are everything except `LYRICS` and `DOWNLOAD_JOB`.

```mermaid
erDiagram
  ACCOUNT ||--o{ TELEGRAM_CHAT : has
  ACCOUNT ||--o{ TRACK_COPY : scopes
  TRACK_COPY ||--o| TELEGRAM_AUDIO : telegram
  TRACK_COPY ||--o| LOCAL_AUDIO : local
  TRACK_COPY }o--|| DUPLICATE_CLUSTER : member
  DUPLICATE_CLUSTER ||--o{ DUPLICATE_EDGE : explains
  DUPLICATE_EXCEPTION }o--|| TRACK_COPY : forbids
  ARTIST ||--o{ COPY_ARTIST : credited
  TRACK_COPY ||--o{ COPY_ARTIST : has
  ALBUM ||--o{ COPY_ALBUM : contains
  TRACK_COPY ||--|| COPY_ALBUM : placed
  ARTIST ||--o{ ALBUM : primary
  PLAYLIST ||--o{ PLAYLIST_ITEM : contains
  PLAYLIST_ITEM }o--o| DUPLICATE_CLUSTER : follows
  PLAYLIST_ITEM }o--|| TRACK_COPY : pins
  DUPLICATE_CLUSTER ||--o| PLAY_STATS : counts
  SAF_ROOT ||--o{ LOCAL_AUDIO : covers
  TRACK_COPY ||--o| LYRICS : optional
  TRACK_COPY ||--o| DOWNLOAD_JOB : optional
```

## v1 tables

Column types are SQLite types. `not null` unless marked null. Booleans are integers 0 or 1. Epoch times are integers, milliseconds, except `message_epoch_sec`.

### account

| Column | Type | Notes |
|---|---|---|
| id | text pk | `AccountId` |
| kind | text | `telegram` or `demo` |
| display_name | text | |
| created_at_ms | integer | |

No phone number column.

### telegram_chat

Primary key `(account_id, chat_id)`.

| Column | Type | Notes |
|---|---|---|
| account_id | text | |
| chat_id | integer | |
| title | text | |
| chat_type | text | `channel`, `group`, `private`, `bot`, `other` |
| imported | integer | 1 if the user selected it |
| priority_rank | integer null | higher wins preference rule 5. null means 0 |
| last_synced_at_ms | integer null | |

### saf_root

| Column | Type | Notes |
|---|---|---|
| id | text pk | |
| tree_uri | text | persistable URI |
| display_name | text | |
| added_at_ms | integer | |

### track_copy

| Column | Type | Notes |
|---|---|---|
| id | text pk | `CopyId` |
| account_scope | text | account id or `device` |
| title | text | resolved display title |
| artist_display | text | joined display string |
| album_display | text null | |
| duration_ms | integer | |
| bitrate_bps | integer null | |
| codec | text | `AudioCodec` name |
| lossless | integer | |
| size_bytes | integer null | |
| fast_hash | text null | hex xxHash64, nullable until hashed |
| source_kind | text | `telegram`, `mediaStore`, `saf` |
| cluster_id | text null | fk |
| manual_preferred | integer | 1 if this copy is the user's pin |
| hidden | integer | Phase 2 uses it. v1 writes 0 |
| added_at_ms | integer | |
| updated_at_ms | integer | |

### telegram_audio

Primary key `copy_id`. Unique `(account_id, chat_id, message_id)`.

| Column | Type | Notes |
|---|---|---|
| copy_id | text | |
| account_id | text | |
| chat_id | integer | |
| message_id | integer | |
| remote_unique_id | text | indexed |
| remote_file_id | text | |
| mime | text null | |
| file_name | text null | |
| caption | text null | |
| message_epoch_sec | integer | |
| downloaded | integer | 1 when TDLib reports a complete local file |
| local_path | text null | current path, may go stale; not a license to skip `getFile` |

Do not store the session `fileId`.

### local_audio

Primary key `copy_id`.

| Column | Type | Notes |
|---|---|---|
| copy_id | text | |
| locator_kind | text | `mediaStore` or `saf` |
| media_store_id | integer null | |
| volume_name | text null | |
| document_uri | text null | |
| display_path | text | |
| size_bytes | integer | |
| mtime_ms | integer | |
| relative_folder | text | for the Phase 2 folder view |
| saf_root_id | text null | |

### duplicate_cluster

| Column | Type | Notes |
|---|---|---|
| id | text pk | `cl:` + uuid |
| level | text | highest-confidence edge in the cluster: L1 above L2 above L3 |
| preferred_copy_id | text | |
| preference_source | text | `rules` or `manual` |
| member_count | integer | |
| updated_at_ms | integer | |

### duplicate_edge

Unique ordered pair `(copy_lo, copy_hi)` where `copy_lo < copy_hi` lexicographically.

| Column | Type | Notes |
|---|---|---|
| copy_lo | text | |
| copy_hi | text | |
| level | text | |
| updated_at_ms | integer | |

### duplicate_exception

Same ordered pair primary key. An exception removes the edge and prevents it from returning.

| Column | Type | Notes |
|---|---|---|
| copy_lo | text | |
| copy_hi | text | |
| created_at_ms | integer | |

### artist

| Column | Type | Notes |
|---|---|---|
| id | text pk | |
| display_name | text | |
| sort_key | text | folded |

### artist_alias

| Column | Type | Notes |
|---|---|---|
| alias_key | text pk | folded key |
| artist_id | text | |

### album

| Column | Type | Notes |
|---|---|---|
| id | text pk | |
| artist_id | text null | primary artist |
| display_name | text | |
| sort_key | text | |
| year | integer null | |

### copy_artist

Primary key `(copy_id, artist_id)`.

| Column | Type | Notes |
|---|---|---|
| copy_id | text | |
| artist_id | text | |
| position | integer | 0 is primary |

### copy_album

Primary key `copy_id` (a copy belongs to one album in v1).

| Column | Type | Notes |
|---|---|---|
| copy_id | text | |
| album_id | text | |
| disc | integer | default 1 |
| track_number | integer null | |

### playlist

| Column | Type | Notes |
|---|---|---|
| id | text pk | |
| kind | text | `favorites`, `user`, `smart` |
| title | text | |
| pinned | integer | |
| sort_index | integer | |
| rules_json | text null | Phase 3 |
| created_at_ms | integer | |
| updated_at_ms | integer | |

Seed one row on database create: kind `favorites`, id `playlist:favorites`.

### playlist_item

Primary key `(playlist_id, position)`.

| Column | Type | Notes |
|---|---|---|
| playlist_id | text | |
| position | integer | |
| cluster_id | text null | |
| pinned_copy_id | text | the copy the user acted on |

### play_stats

| Column | Type | Notes |
|---|---|---|
| cluster_id | text pk | use `cl:solo:{copyId}` key when the copy has no cluster yet. When a cluster appears, the repository adds the solo stats into the cluster and deletes the solo row |
| play_count | integer | |
| last_played_at_ms | integer null | |
| total_listened_ms | integer | |

A play counts once per listening session when position crosses 30 seconds or half the duration, whichever comes first. Skipping before that does not count.

### playback_queue

| Column | Type | Notes |
|---|---|---|
| position | integer pk | |
| entry_id | text | |
| copy_id | text | |
| origin | text | `context` or `userQueue` |

### playback_state

Single row, `id = 1`.

| Column | Type | Notes |
|---|---|---|
| id | integer pk | always 1 |
| current_index | integer | |
| position_ms | integer | |
| shuffle | integer | |
| repeat_mode | text | |
| context_label | text null | |
| unshuffled_json | text | ordered entry ids, because shuffle display order is `playback_queue` |
| updated_at_ms | integer | |

### library_meta

| Column | Type | Notes |
|---|---|---|
| key | text pk | |
| value | text | |

Keys: `mediastore_generation`, `last_local_scan_ms`, `schema_note`.

### hidden_items

Schema version 6. `Migration5To6` creates the table. Existing library rows are not rewritten.

| Column | Type | Notes |
|---|---|---|
| id | integer pk | autoincrement |
| kind | text | `FOLDER` or `SONG` |
| key | text | normalized folder path, or a stable song key (`ms:<mediaStore id>`, `tg:<file unique id>`, `uri:<content uri>`, `copy:<id>`) |
| label | text | title or folder name shown in Settings |
| created_at_ms | integer | |

Unique on `(kind, key)`. A folder key hides that folder and every song whose relative folder is the same path or a path under it. The row stays in `track_copy` and in user playlists. The library repository is the only filter. Unhide deletes the row.

### search index

If P0-10 proves FTS on the bundled driver, add virtual table `copy_fts` external-content on `track_copy` with columns `title_fold`, `artist_fold`, `album_fold`. Triggers keep it updated. If the spike fails, add ordinary columns `title_fold`, `artist_fold`, `album_fold` on `track_copy` and search with `LIKE` prefix queries. Do not ship both.

## Indexes

- `telegram_audio(remote_unique_id)`
- `telegram_audio(account_id, chat_id)`
- `local_audio(size_bytes, fast_hash)`
- `track_copy(cluster_id)`
- `track_copy(source_kind)`
- `track_copy(title)`
- `artist(sort_key)`
- `album(sort_key)`
- `playlist_item(cluster_id)`

## Foreign keys

`ON DELETE CASCADE` from `track_copy` to `telegram_audio`, `local_audio`, `copy_artist`, `copy_album`, and playlist items that pin the copy. Deleting a cluster nulls `track_copy.cluster_id` rather than deleting copies.

## Later migrations

| Version | Ticket phase | Adds |
|---|---|---|
| v2 | Phase 3 | `lyrics(copy_id pk, source, raw, offset_ms, fetched_at_ms)` |
| v2 | Phase 3 | `download_job(key pk, copy_id, priority, attempts, explicit, sequence, state)` |

Write a `MigrationTest` for each step. v1 to v1 is an in-memory open test: create, seed one copy, read it back.

## DataStore keys

File `nava_settings.preferences_pb` via DataStore Preferences. One string key `settings_json` holding `AppSettings` serialized with kotlinx.serialization. Unknown enum values decode to the default for that field so a newer build can roll back during development. This is the only DataStore file in MVP.

## What is not stored

- `api_id`, `api_hash`, TDLib encryption key (SecureStore).
- Session database (TDLib's own files).
- Phone numbers and login codes.
- Stream bytes (files, see caching doc).
