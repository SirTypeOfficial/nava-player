# Nava handbook

## خلاصه فارسی

نوا (نام موقت) یک موزیک‌پلیر حرفه‌ای اندروید است که موسیقی را از تلگرام، فقط با TDLib رسمی و `api_id` / `api_hash` خود کاربر، و از حافظهٔ دستگاه در یک کتابخانه نشان می‌دهد. تکرارها تشخیص داده و در صورت تمایل کاربر مخفی می‌شوند. چند تم، متن همگام، و معماری Kotlin Multiplatform برای یک اپ iOS در آینده جزو طرح است.

این مخزن فعلاً فقط سند پیاده‌سازی است. دامنه و اولویت‌ها در [`PLAN.md`](PLAN.md) است. جایی که آن طرح تصمیم را باز گذاشته، این مجموعه یک پیش‌فرض انتخاب کرده و آن را در [`adr/`](adr/) با وضعیت **Proposed** ثبت کرده است. تا وقتی صاحب محصول ADR را رد نکرده، پیاده‌سازی همان پیش‌فرض است.

فاز ۰ اسکلت پروژه است. فاز ۱ (MVP) یعنی ورود تلگرام یا حالت دمو، موسیقی محلی، کتابخانهٔ واحد، مخفی‌کردن duplicate در سطح L1 تا L3، پخش با Media3، علاقه‌مندی‌ها، جستجوی پایه، تم پایه، و زبان انگلیسی/فارسی. لیریکس همگام، مدیر دانلود، اکولایزر و ویجت در MVP نیستند؛ مشخصاتشان نوشته شده تا فاز خودشان بدون ابهام شروع شود.

نام، لوگو و نشان GramMusic استفاده نمی‌شود. لایسنس ما GPL-3.0-or-later است. الگوریتم‌های الهام‌گرفته فقط از commit `8eb5080` به بعد آن پروژه برداشته شده‌اند.

شروع کار برای عامل پیاده‌سازی: [`../AGENTS.md`](../AGENTS.md) و سپس [`IMPLEMENTATION_GUIDE.md`](IMPLEMENTATION_GUIDE.md).

---

## 1. Product vision

Nava is a local-first music player. It plays audio the user already has in two places:

- their own Telegram account, through official TDLib, with the user's own `api_id` and `api_hash`
- audio files already on the device, through MediaStore and folders the user picks with the Storage Access Framework

Those copies appear in one library. Each row shows where it came from. Artists and albums merge across sources. The user can hide duplicate copies and can always open the copies that were hidden.

The Android app is the product that ships first. The shared core is Kotlin Multiplatform so a later iOS app can reuse the library, duplicate engine, playlists, lyrics, metadata, and download scheduler. Playback and OS integration stay native: Media3 on Android, AVFoundation on iOS.

The temporary product name is **Nava**. The application id is `io.github.sirtypeofficial.nava`. Both stay until the product owner confirms or replaces them ([ADR-0007](adr/0007-product-identity.md)).

## 2. Principles

1. **Official Telegram only.** TDLib is the only Telegram integration. No HTML scraping, no unofficial HTTP clients, no bot-token impersonation of a user account.
2. **The user's credentials stay the user's.** The app does not ship a real `api_id` or `api_hash`. Each person gets their own from `https://my.telegram.org/apps`.
3. **Read the library. Do not message people.** MVP code never sends a Telegram message. Later phases send only after an explicit action (profile-music edit, report, block, leave, join).
4. **Nothing is deleted in Telegram.** Hiding a duplicate changes the local library only. Deleting a local file goes through the system delete request and a confirm step. The app never deletes files on its own.
5. **One library.** Screens do not keep a separate Telegram catalog and a separate local catalog. Source is a filter and a badge, not a mode that splits the product.
6. **Pure logic is shared and tested.** Duplicate detection, metadata parsing, merge, search ranking, queue rules, the download scheduler, LRC parsing, and smart-playlist evaluation live in `commonMain` and have table-driven tests. UI calls those functions. UI does not reimplement them.
7. **Platform edges are interfaces.** ExoPlayer, MediaStore, JNI, Keystore, and WorkManager are behind interfaces defined in `commonMain`.
8. **Hide is reversible and explainable.** Every hidden duplicate still has a cluster, a confidence level, and a way to say "these are not the same".
9. **Secrets and private content stay out of logs and git.** Phone numbers, login codes, passwords, `api_hash`, session files, and message text are not logged or committed.
10. **GramMusic is a source of ideas, not our brand.** Credit the original contributors. Do not use that product's name, logo, icon, channel, or legal text.
11. **Small sessions.** Each implementation ticket in the guide is one Cursor session, one focused change, tests included.
12. **Grok only, docs before code.** Implementation sessions use Grok models, do not spawn computer-use, browser-testing, or explore subagents, and follow this handbook plus the spec for the ticket.

## 3. Glossary

| Term | Meaning |
|---|---|
| Copy | One playable file or Telegram audio message. Identity is `CopyId`. Two forwards of the same file are two copies. |
| `CopyId` | `tg:{accountId}:{chatId}:{messageId}`, `ms:{volume}:{mediaStoreId}`, or `saf:{sha256(documentUri)}`. |
| Cluster | A set of copies the duplicate engine considers the same recording. Identity is `ClusterId` (`cl:` + UUID). Play counts attach to the cluster. |
| Preferred copy | The one copy a cluster shows when hiding is on. Chosen by rules unless the user pinned another. |
| Source | `Telegram`, `MediaStore`, or `Saf`. Shown as a badge. |
| `remoteUniqueId` | Stable TDLib id of the file bytes. Same value across forwards and sessions. Used for L1 duplicates and playlist stability. Not a `CopyId`. |
| `remoteFileId` | TDLib remote file id. Used to reopen a downloaded file with `getRemoteFile` after a restart. |
| `fileId` | TDLib local file id. Valid for the current process only. Never stored as something to trust later. Persisted snapshots store `-1` and resolve again. |
| Account | One Telegram login or the demo account. Schema is multi-account from day one. UI edits one account until Phase 4. |
| Demo mode | A signed-out session backed by `MockTelegramClient` and bundled CC0 clips. No network, no real credentials. |
| Import | The user's choice of which chats and channels feed the library. Not a copy of the whole account. |
| SAF root | A folder tree the user granted with `ACTION_OPEN_DOCUMENT_TREE`. |
| Hide duplicates | A library filter. Preferred copy stays visible. Other members stay in the database. |
| Queue context | Tracks that came from the album, playlist, chat, or search the user pressed play on. |
| User queue | Tracks the user added with Play next or Add to queue. They play before the rest of the context and stay in insertion order when shuffle is on. |
| Stream cache | Partial and completed files kept so playback can seek. Evictable up to a byte budget. |
| Offline copy | A file the user explicitly asked to keep. Not evicted by the stream budget. |
| Token | A named design value (color, type, space, radius, elevation, motion). Themes swap tokens. Components do not hard-code colors. |
| `foss` / `gms` | Product flavors. `foss` is the default and has no Firebase or Play Services. `gms` may add them later. |
| commonMain | Kotlin source compiled for every target. If it needs Android, it is in the wrong place. |

## 4. Scope

Priorities match [`PLAN.md`](PLAN.md) section 4.5. **P0** is MVP (Phase 1). **P1** is required for 1.0. **P2** is 1.x. **P3** is optional. Phase numbers match PLAN section 10.

### 4.1 MVP (Phase 1, P0)

- Telegram sign-in: `api_id` / `api_hash`, phone, code, 2FA, optional QR, errors, logout with data wipe.
- Demo mode with a mock client.
- Import chats and page that chat's audio into the library.
- Local library: MediaStore plus SAF folders, basic tags, embedded art, sidecar `.lrc` and `cover.jpg` discovered but lyrics UI comes later.
- Unified Songs, Albums, and Artists, with source badges and a source filter.
- Duplicate levels L1–L3, hide toggle (default off), badge, long-press to pick another copy. Full review screen is Phase 3.
- Playback: Media3 `MediaLibraryService`, stream from TDLib, gapless, queue, shuffle, repeat, resume, lock screen, media notification.
- Mini player and Now Playing without lyrics or sleep timer.
- Favorites (heart). Custom playlists are Phase 2.
- Library search over title, artist, and album. Live Telegram search and inline bots are later.
- Themes: system / light / dark / AMOLED, Material You on API 31+, three presets (Ink, Ocean, Firuze).
- English and Persian, including RTL.
- `foss` debug APK. The `gms` source set exists and stays empty of proprietary SDKs.

### 4.2 1.0 (Phases 2–5, P1 plus the release work)

Phase 2 adds the rest of the library: custom playlists with pin, sort, and undo; auto playlists; artist follow; Home; folders; genres and years; full search; hidden songs; multi-select; profile music; progressive shuffle; speed and pitch; sleep timer; playback retry; headset controls.

Phase 3 adds the download manager, offline mode, synced lyrics, two-stage artwork, tag editing, Telegram tag overrides, the duplicate review screen, L4 suggestions, Telegram fast-hash, smart playlists, M3U, listening stats, inline music bots, and report / block / leave.

Phase 4 adds the equalizer and ReplayGain, crossfade, A-B repeat, widgets, Android Auto, richer notifications, the full theme editor, share card, backup, multi-account UI, `ar` / `ru` / `es`, and the optional `gms` analytics flavor.

Phase 5 is the 1.0 hardening pass (R8, baseline profile, accessibility, battery) and then 1.x work: Chromecast, Wear OS, scrobbling, voice notes, Chromaprint, lyric translation, CUE sheets, AI playlists. Those 1.x items stay behind a flag that defaults to off.

### 4.3 Later iOS (Phase 6)

An Xcode shell, AVFoundation behind `PlayerController`, TDLib via `td_json_client`, and the shared Compose screens that are already in common code. Not part of the Android MVP backlog.

## 5. Non-goals

- A Telegram messenger, secret chats, or the legacy chat screen from the iOS app.
- Scraping, stream-ripping, or any catalog of music the user does not already have.
- A Nava backend, accounts, or analytics in the `foss` flavor.
- Shipping GramMusic branding, legal copy, or the `@GramMusicApp` channel prompt.
- Putting a real `api_hash` in the repo, the APK source, or CI logs.
- `MANAGE_EXTERNAL_STORAGE`.
- Creating a new Telegram account inside the app (`authorizationStateWaitRegistration` is an error screen, not a sign-up flow).
- Automatic file deletion, automatic merge that the user cannot undo, or hiding duplicates by default.
- Firebase, Maps, Cast, or Play Services in `foss`.
- Writing the iOS app, Wear app, or Android Auto browse tree during Phase 0 or 1.
- Implementing voice notes, AI playlists, or Chromaprint before their phase, even as hidden screens.

## 6. Quality bar

A ticket is done when all of these hold:

- Acceptance criteria in the implementation guide are true.
- New pure logic has unit tests, including the edge cases named in the algorithm spec.
- `commonMain` has no Android, ExoPlayer, OkHttp, java.awt, or Hilt imports.
- User-facing errors use a string resource key. Raw exception text is not shown.
- Logs do not contain phone numbers, codes, passwords, hashes, or message bodies.
- UI work names the screen spec it implements. Compose uses design tokens, not raw hex in feature screens.
- Touch targets are at least 48dp. Icons that mean something have content descriptions. Text contrast meets WCAG AA against the token pairs in the design system.
- Persian layout uses `start` / `end` and is checked in RTL.
- The debug `foss` variant builds. Tests for the touched modules pass.
- Kotlin files start with the SPDX header in [License](#8-license-and-credit).
- No new product scope sneaks in. If a spec and a ticket disagree, the ticket's phase wins and the discrepancy is fixed in the docs in the same change.

Device login and listening on a real phone are a human checklist at the end of a phase, not something an agent claims to have done.

## 7. Contribution

- Read [`../AGENTS.md`](../AGENTS.md) before changing code.
- One ticket, one branch, one pull request. Conventional Commits (`feat`, `fix`, `docs`, `refactor`, `test`, `chore`, `build`).
- Use a `Signed-off-by` trailer (Developer Certificate of Origin).
- Do not push to `master`.
- Do not add a dependency whose license is incompatible with GPL-3.0-or-later. Apache-2.0, MIT, BSD, MPL-2.0, LGPL, and BSL-1.0 are fine. Record the license in the PR.
- Do not copy Swift files in. Reimplement the behavior described in `docs/algorithms/` and credit the idea.
- UI copy comes from the string catalogs, English first, Persian in `values-fa`. Do not hard-code sentences in composables.
- Update the spec in the same PR if behavior changes. The docs are the contract.
- An agent session uses Grok models only and does not spawn computer-use, browser-testing, or explore subagents.

## 8. License and credit

- This project is **GPL-3.0-or-later**. The full text is [`../LICENSE`](../LICENSE). The notice is [`../NOTICE`](../NOTICE).
- Upstream GramMusic for iOS is GPL-2.0-or-later **from commit `8eb5080` onward**. Earlier history used a personal-use license and is out of bounds. Do not read, quote, or port it.
- Required credit line, in the About screen and in the README:

  > Portions derived from GramMusic for iOS, Copyright (C) 2026 GramMusic contributors, https://github.com/TheMalenia/grammusic-ios, GPL-2.0-or-later.

- Every Kotlin and Gradle Kotlin file begins with:

  ```text
  // SPDX-License-Identifier: GPL-3.0-or-later
  // Copyright (C) 2026 Nava contributors
  ```

  Files that translate a GramMusic algorithm add a third line:

  ```text
  // Portions derived from GramMusic for iOS (GPL-2.0-or-later), commit 8eb5080 onward.
  ```

- TDLib stays BSL-1.0 and is built with OpenSSL 3.x. Fonts stay OFL and ship with their license files.
- The About screen lists open-source notices. Use a library such as AboutLibraries when the app exists. Do not write that screen in Phase 0.
- GPL does not grant trademark rights. "GramMusic", its logo, its icon, and its channel stay unused.

## 9. Decisions already defaulted

These were open in PLAN section 13 or in the stack table. Implementation follows them while their ADR status is Proposed. The product owner can reject an ADR before the ticket that would make it expensive.

| Topic | Default | ADR |
|---|---|---|
| Shared core from the first commit | Yes, KMP, iOS target compiles, iOS app waits | [0001](adr/0001-kmp-from-day-one.md) |
| TDLib packaging | Android uses official Java/JNI (`TdApi`, `libtdjni.so`), 1.8.69. `td_json` stays the recorded later iOS option. Pin: [`TDLIB_VERSION.md`](TDLIB_VERSION.md). | [0002](adr/0002-tdlib-packaging.md) |
| Database | Room KMP, unless the Phase 0 FTS spike fails | [0003](adr/0003-room-kmp-vs-sqldelight.md) |
| DI | Koin | [0004](adr/0004-koin-vs-hilt.md) |
| Playback service | Media3 `MediaLibraryService` | [0005](adr/0005-media3-service-design.md) |
| Flavors | `foss` default, `gms` optional and empty in MVP | [0006](adr/0006-foss-gms-flavors.md) |
| Name, id, palette names | Nava, `io.github.sirtypeofficial.nava`, palettes Ink / Ocean / Firuze | [0007](adr/0007-product-identity.md) |
| Navigation | Navigation Compose, type-safe routes, shared where the API allows | [0008](adr/0008-navigation.md) |
| Duplicate policy | L1–L3 may auto-hide; L3 blocked by version words; toggle defaults off | [0009](adr/0009-duplicate-policy.md) |
| Tag reading in MVP | `MediaMetadataRetriever` only | [0010](adr/0010-tag-reading-mvp.md) |
| Relationship to upstream | Independent GPL project under the temporary name; no agent outreach | [0011](adr/0011-independent-fork.md) |
| Accounts | `accountId` in the schema; one account in the UI until Phase 4 | [0012](adr/0012-single-account-schema.md) |

Also fixed by this handbook, without a separate ADR:

- Do not pull lyrics, sleep timer, equalizer, widgets, or the download manager into MVP.
- Favorites ship in MVP. Custom playlists ship in Phase 2.
- In-app credential entry is the product path. `local.properties` only pre-fills debug builds.
- Voice notes stay off until Phase 5.
- On the Windows PC, the recommended way to free drive C is to **move** the Docker disk to `D:\Docker`, not to prune it. The owner chooses. Agents do not move or delete that disk.
- Gradle, AGP, Kotlin, and library versions are pinned in the first skeleton ticket after checking the compatibility matrix that week. The guide names the machine's known JDK and a Gradle 9.2 starting point. It does not invent an AGP version.

## 10. Where to read next

| Question | Document |
|---|---|
| Why this product, what is in MVP | this handbook and [`PLAN.md`](PLAN.md) |
| Modules, interfaces, threads, errors | [`architecture/`](architecture/) |
| What the user does step by step | [`user-flows/`](user-flows/) |
| What a screen contains | [`screens/`](screens/) |
| How a pure function behaves | [`algorithms/`](algorithms/) |
| Colors, type, components, RTL | [`ui/`](ui/) |
| What to code next | [`IMPLEMENTATION_GUIDE.md`](IMPLEMENTATION_GUIDE.md) |
| Agent skills and path map | [`SKILLS.md`](SKILLS.md) |
| Session handoff | [`PROGRESS.md`](PROGRESS.md) |
| TDLib version pin | [`TDLIB_VERSION.md`](TDLIB_VERSION.md) |
| Why a default was chosen | [`adr/`](adr/) |
