# Nava project memory

This is the durable project memory for **Nava**, the Android music player in [SirTypeOfficial/nava-player](https://github.com/SirTypeOfficial/nava-player) (private, default branch `master`).

Agents and tools must read this file at the start of a Nava session, then follow the standing rules in [AGENTS.md](../AGENTS.md) and [docs/ai/AGENT_CORE.md](ai/AGENT_CORE.md). **Do not duplicate this document.** When a decision is made, append a dated entry to the [decision log](#6-key-decisions-log) in the same pull request as the change.

Compiled on 23 November 2026 (Asia/Tehran) from the GramMusic Android Grok Bot agent's full conversation history (agent id `a54541b8-3c79-460b-8d43-90cd39655d19`), the repository docs and `CHANGELOG.md`, and the owner's later workflow decision of 23 November 2026. Nothing below is invented. Items that were not clearly settled are marked **uncertain**.

Related documents (source of detail, not a second memory):

- Product screens and defaults (Persian): [docs/PRODUCT_SPEC.fa.md](PRODUCT_SPEC.fa.md) — still useful, but parts of §§14–15 are stale; this file wins on later decisions.
- Handbook, plan, architecture, screen specs, algorithms: [README.md](../README.md) documentation tables.
- Feature status by version: [CHANGELOG.md](../CHANGELOG.md), [docs/ROADMAP.md](ROADMAP.md), [docs/PROGRESS.md](PROGRESS.md).
- Telegram download reuse: [docs/specs/telegram-downloads-reuse.md](specs/telegram-downloads-reuse.md).
- ADRs: [docs/adr/](adr/).

---

## 1. Vision and goal

Nava is a professional Android music player for **music the user already has**: files on the phone, and audio from the user's own Telegram account, shown in **one library**. It is an independent program inspired by the open-source iOS app [GramMusic](https://github.com/TheMalenia/grammusic-ios) (Swift, GPL-2.0-or-later from commit `8eb5080` onward; author @Haskeptic). Nava must have **feature parity with that source plus extra features**, and it must feel like a product someone would pay for: fast, reliable, and polished.

The owner's opening ask (15 November 2026, paraphrased): he wanted a great Android music player that plays both Telegram and local music, can hide duplicates, supports several themes, and is structured so an iOS app can be built later.

Exact ask: «میخوام یه موزیک player خفن اندروید داشته باشم که هم از telegram و هم لوکال با قابلیت مخفی کردن duplicate ها و .... همه قابلیت های ممکن رو میخوام پشتیبانی از چند تم به همراه آینده نگری برای توسعه برای ios» — *I want a great Android music player for both Telegram and local, with hiding duplicates, every capability we can support, several themes, and foresight for later iOS development.*

After testing 0.3.0 he raised the bar: «میخوام خیلی ایدئال به این برنامه نگاه کنی و چشم انترپرایز بهش داشته باشی و فرض کنی که قراره این برنامه رو بفروشیم باید واقعا ارزش خرید داشته باشه» — *Look at it ideally, with an enterprise eye, as if we will sell it; it has to be worth buying.*

Working name: **Nava**. Application id: `io.github.sirtypeofficial.nava`. README still calls the name temporary. The owner has used Nava consistently and has not asked to rename it. **Uncertain:** whether "Nava" is now the final public name.

Nava is not affiliated with Telegram or with the GramMusic brand. It must never use the GramMusic name, logo, or branding.

---

## 2. Target users

- **Primary user today:** MohammadReza Vazifeh (SirTypeOfficial), in Shiraz. Daily driver is a POCO X6 Pro (arm64). His library is large (he has reported more than six thousand tracks, and at one point about 8,643 indexed songs plus a large Telegram download collection, on the order of tens of gigabytes). He tests signed APKs from GitHub Releases on that phone and reports bugs with screenshots.
- **Intended later audience:** Android users who want a serious offline player that also understands Telegram downloads and (when they choose to sign in) their Telegram audio library. English and Persian (RTL) are first-class. Other languages are deferred.
- **Distribution today:** free, GitHub Releases only, repository stays private until the owner says otherwise. Google Play and F-Droid are planned later (a draft F-Droid recipe exists; it has not been submitted). Shizuku, used for access to Telegram's protected download folder, is free.

---

## 3. Feature requirements

Status is relative to **Nava 0.8.4** (latest published release, 19 November 2026) plus owner feedback after that build. "Done" means shipped in a released version according to `CHANGELOG.md`. "In progress / planned" includes the 0.8.5 backlog, which must **not** be started until the owner says «تموم شد» (*I'm done [listing items]*).

### 3.1 Done (shipped)

- Local library: MediaStore scan, Songs / Albums / Artists, album art, English + Persian (RTL), Persian/Arabic letter folding (ي/ی, ك/ک).
- Background playback: Media3 `MediaSessionService`, notification, lock screen, seek, shuffle, repeat.
- Mini player and full Now Playing, queue sheet, gapless playback, optional crossfade, ReplayGain, equalizer, skip silence, speed/pitch.
- Search over songs, albums, and artists (no hard 100-result cap). As of 0.8.4, songs played from results appear under **Recently picked** (not typed queries).
- Duplicate detection (L1–L3) and a persisted "Hide duplicates" switch; preferred copy per group.
- Theme engine: light / dark / system, AMOLED black, palettes and accents, Material You on Android 12+, optional colors from cover art. Default is dark-first with green accent `#1DB954` (kept for now at the owner's request).
- Playlists: create, edit, reorder, favorites / Liked Songs, M3U import/export. Smart shelves: Recently played, Most played, Recently added, and related Home shelves (favorites, top artists, "not heard in a while", and similar). 0.8.3 opened Recently played / Recently added / Most played as lists of up to 1,000 songs.
- Queue / "Next up" *setting exists*: Same list, Same folder, Same album, File name order, Whole library — **but the owner reported on 21 November 2026 that this setting is not actually honored** (see §8).
- Sleep timer (including fade and "end of current track"); survives process death.
- Home, Library, and Folders as designed in 0.8.0–0.8.1: Continue listening, pinned folders first on Home, Telegram / on-device "new" shelves, empty-library scan card. Search is a **separate button**, like Octave, not a fourth tab.
- Folders tab: name, parent path, song count, covers, sort, play/shuffle in file-name order, hide folder or song, pin. Long-press menu (0.8.2): Play, Shuffle, Pin, Hide, Exclude from scan, Folder settings.
- Telegram: official TDLib only (pinned in `docs/TDLIB_VERSION.md`, 1.8.69). Reuse files already downloaded by official Telegram and forks (Telegram X, Plus, Nekogram, and others); never download them again. Matching: file name + exact size + duration/title/performer; head hash as tie-breaker. Shizuku access to `Android/media/...` Telegram folders. Grouping by chat/channel and by embedded tags (title, artist, album, cover), not by ugly Telegram file names.
- Telegram **sign-in is hidden in 0.8.1 and later** (owner priority: first make on-device Telegram downloads work). Phone, QR, custom API keys, and chat selection remain in the app but are not shown in this version. Built-in api_id/api_hash come from `~/.nava-keys/telegram.properties` at build time, never from the git repo.
- Promo text (@handles, site names, Telegram ads) is stripped from displayed titles/artists/albums; files and stored tags are not rewritten.
- Lyrics: sidecar `.lrc` and tags, plus Settings choice **Offline only** or **Offline + online (LRCLIB)**. Online is used only when the device has no lyrics; results are cached; LRCLIB is credited. (This supersedes an earlier "offline only" default and a stale "out of scope" line in PRODUCT_SPEC §14.)
- Widget (Now Playing), Android Auto browse/search, TalkBack/accessibility work, privacy policy in Settings and `docs/PRIVACY.md`.
- Incremental / paged library scan; songs already found can play while the first scan continues; baseline profile for faster first open (quality of the generated profile has been uneven — see gaps).
- Swipe actions on song rows (like / queue / play next / hide), Go to folder, Jump to now playing, context sheet, Settings search, folder and Telegram-group pins, optional launcher shortcuts for the top pinned folders.
- Full player: swipe down anywhere to collapse (0.8.2).
- foss / gms flavors: foss has no Google/Firebase/Play/ML Kit (`verifyFossGoogleFree`). gms has Firebase Crashlytics only, opt-in, off by default. Project id: `nava-music-player` (display name Nava Player). Config lives only in `~/.nava-keys/`.
- Release signing key lives only in `~/.nava-keys/`; every update must use the same upload key. arm64-v8a and universal signed APKs are published for the owner to install over the previous build.

### 3.2 In progress / blocked on the owner (0.8.5 backlog)

Collected 21 November 2026 from the owner's device test of 0.8.4. The GramMusic Android agent must not start this work until he says «تموم شد». All twelve items were accepted for 0.8.5:

1. Folder detail header: song count + total duration.
2. Folder detail: right-side alphabet fast-scroller showing **only** letters that exist among those songs (including Persian letters).
3. The same filtered alphabet scroller on the Folders list (letters that folder names start with).
4. Performance: first launch and indexing are still very slow; after indexing it is faster but jank is still clearly felt. Optimize both.
5. Mini player swipe: left = next, right = previous; smooth animation with the incoming cover; snap back if the swipe is partial. Bugs while swiping: cover disappears; play/next buttons disappear.
6. Library: a **Recently picked** row and its own page, alongside Recently played and Most played, using the same items as Search's Recently picked.
7. **Bug:** when a track ends and auto-advances, the full player, mini player, and Home "Continue listening" stay on the old track (seek bar stuck at the end) while the notification correctly shows the next track. UI must observe media-item transitions. Also check a blank Recently played tile named `mp3_89111` (no cover/name).
8. Full player: swipe up from the bottom opens the play queue (bottom sheet); swipe down closes it. The Queue button stays.
9. **Bug:** Recently played and Most played are unreliable — a newly played track is sometimes not recorded. Likely the same root cause as item 7 (missed transition events, including auto-advance and notification skip). Every play must be recorded, latest first, with live-updating counts, and covered by tests.
10. Folders list: swipe right toggles pin/unpin (pinned folders on top, pin icon, persisted). Swipe left: no action.
11. **Bug:** Settings > Playback > "Next up" (Same list / Same folder / Same album / File name order / Whole library) is not honored. The queue must be built from the selected mode at play time, with a test per mode.
12. In-app Debug log (Settings): only errors, crashes, and targeted diagnostics for recurring bugs (track-transition/UI sync, Recently/Most played, Next up, cover loading). **No** per-song index or play logs (library is 6,000+ songs). Compact coded lines (for example `E 18:34 PLR01 queue empty`), ~200-line ring buffer, dedupe repeats with a count, Copy-all and Clear, no secrets or unnecessary paths, persisted across a crash.

The agent told the owner that complete removal of slowness cannot be promised in advance, but this round will use the debug log and numbers from his phone.

### 3.3 Planned (spoken, not in 0.8.5)

- Bring the product to a state where he can **use it daily** and later versions are updates, not rebuilds. Exact ask: he wanted «یه نسخه خیلی خیلی عمیق و کامل» — *a very deep, complete version* — that he can actually use, with later work being ordinary updates.
- Prefer each test build to include **every feature already discussed**, not a thin slice. Exact ask: «ترجیح میدم نسخه ای ک ارایه میکنی تا من تست کنم همه قابلیت هایی ک راجبش حرف زدیم رو داشته باشه».
- UI should feel as professional as Spotify / patterns learned from Octave (glass bottom bar, adaptive color from cover, floating mini player) — but after 0.8.0 he asked to **stop redesigning the UI** and put speed, Telegram-on-device, and correctness first. Do not drive a new visual redesign unless he asks.
- Google Play after a later milestone (he said «فعلا فقط گیت» — *for now only GitHub*). F-Droid when the foss flavor is ready to submit.
- **Nava Wrapped** (annual on-device listening summary, like Spotify Wrapped, no network). Explained to him on 16–17 November 2026; recommended after 1.0 because he wanted current features to work correctly first. He did not pick a version. **Uncertain:** target milestone.
- Future iOS client through the Kotlin Multiplatform `shared/` module (logic in `commonMain`). Not started.
- A later desktop/web client on the bit/Blazor stack was left as an option and is **not** this app (see §6).
- Contacting the GramMusic author about an official Android collaboration was offered at kickoff and was not decided. Nava proceeded as an independent GPL-3.0-or-later program with credit. **Uncertain:** whether he still wants that message drafted.

### 3.4 Owner product defaults (answered 16–17 November 2026)

| Question | Owner answer |
|---|---|
| Revenue | Free for now |
| Play / F-Droid vs GitHub | GitHub only for now |
| Search control | Separate round button, like Octave |
| Accent color | Keep green `#1DB954` for now |
| Pinned folders on Home | Always the first Home shelf |
| Lyrics | Both offline and online, selectable in Settings («هر دو قابل انتخاب در تنظیمات») |
| Telegram QR sign-in | Yes (implemented in 0.8.0; UI currently hidden) |
| minSdk | Stay at 26 (Android 8) |
| Extra 1.0 languages (Arabic, Russian, Spanish) | No for now; make current features work |
| Delete branch `feat/m4-telegram` | He did not know what it was; do **not** delete without a later yes |

---

## 4. Non-goals

Unless the owner later asks otherwise:

- No GramMusic name, logo, or brand.
- No unofficial Telegram protocol, scraping, or third-party Telegram SDKs. Official TDLib only.
- Never re-download a track that Telegram has already saved on the device.
- No online streaming catalogue, radio, "New" storefront, Apple Music / Deezer / Last.fm integration, or Discord login (Octave was studied only as a **UI** reference; it is a Deezer front-end, which Nava is not).
- No Telegram messaging features (send, join, report, block).
- No analytics product in foss; no Crashlytics without explicit opt-in in gms.
- No `MANAGE_EXTERNAL_STORAGE`; no automatic deletion of the user's files.
- No AI-generated playlists (not requested).
- Instagram story export exists in grammusic-ios; it has not been requested for Nava (**uncertain** if it is wanted later).
- Do not make the GitHub repository public without the owner's approval.
- Do not run autonomous nightly workers against Nava. The owner rejected that plan on 23 November 2026. Workers run only when the GramMusic Android agent dispatches a task.
- Never Claude, and never Cursor "fast" / Auto. Cursor, when used, is grok-4.7 (high / 256k or 500k context), not fast.
- Do not print or commit secrets (keystores, `local.properties`, `google-services.json`, `telegram.properties`, api_id/api_hash, TDLib `.so`, generated `TdApi.java`).

---

## 5. Architecture and stack

- **Language / UI:** Kotlin, Jetpack Compose, Material 3.
- **Playback:** Media3 / ExoPlayer, `MediaSessionService`, notifications and system media controls.
- **Shared core:** Kotlin Multiplatform modules under `shared/` (`commonMain` for domain, library, dedup, settings, lyrics parsing, repository interfaces). Android-specific playback, MediaStore, TDLib JNI, and UI live under `android/`. This is so a future iOS app can reuse the core. Platform types must not leak into shared APIs.
- **DI / data:** Koin, Room (KMP schema with migrations), DataStore for settings, Coil for art.
- **Telegram:** official TDLib, version pinned in `docs/TDLIB_VERSION.md`. Built/reproduced outside the repo; `.so` and generated `TdApi.java` are not committed.
- **Flavors:** `foss` and `gms` as in §3.1.
- **minSdk:** 26. Target/compile follow the project catalogs.
- **Build:** Gradle version catalog + `build-logic` convention plugins. Maintainer PC is Windows 11 (DESKTOP-KSKMRNC). SDK, Gradle caches, and worktrees stay on drive **D** (`D:\Dev\...`). PowerShell 5: use `;`, not `&&`. UTF-8 without BOM.
- **Package / modules:** see [docs/architecture/overview.md](architecture/overview.md). That graph wins over skill aliases such as `app-android`.

Why this stack: it maps closely to the Swift/TDLib iOS source, supports background playback and MediaSession, keeps APK size and performance in range for a music player, and stays F-Droid-friendly in the foss flavor.

On 16 November 2026 the owner (via the primary Grok Bot chat) decided **against** building Nava on the bit platform (Blazor Hybrid / .NET MAUI). Native Kotlin was kept because background playback, MediaSession / notification controls, UI performance, APK size, F-Droid friendliness, and a closer mapping from the Swift source outweigh a shared C# codebase. bit remains an option later for a **separate** desktop/web client, not for this app.

---

## 6. Key decisions log

Append new entries at the bottom. Date is the owner's timezone (Asia/Tehran) unless a changelog date is cited.

| Date | Decision | Reason |
|---|---|---|
| 2026-11-15 | Independent Android app named Nava, package `io.github.sirtypeofficial.nava`. Do not use the GramMusic brand. | GPL branding: the iOS name and logo cannot be used without the author's permission. Collaboration with the author was offered and not chosen. |
| 2026-11-15 | License **GPL-3.0-or-later**. Credit grammusic-ios and @Haskeptic. Only consult iOS source from commit `8eb5080` onward (that is when that repo became GPL). | Recommended over GPL-2.0-or-later at kickoff; LICENSE in the repo is GPL-3.0. |
| 2026-11-15 | Kotlin Multiplatform + Compose + Media3 + official TDLib, foss/gms flavors, minSdk 26. | Enables a later iOS port, official Telegram, and a Play-friendly and F-Droid-friendly split. |
| 2026-11-15 | Private repo `SirTypeOfficial/nava-player`, default branch `master`. The GramMusic Android agent merges its own PRs with conventional commits and must not wait for the owner to click merge. | Owner: «لطفاً اصلاً منتظر تأیید من برای پول ریکوست نمون، خودت کامیت کن» — *Do not wait for my PR approval; commit and manage GitHub yourself.* |
| 2026-11-15 | Do not publish the repository publicly without approval. Signed release key created at `~/.nava-keys/` (backup on D:). | Needed for Play and for update continuity; losing the key blocks updates. |
| 2026-11-15 | After 0.3.0 device test: stop sending APKs until the product is more complete; treat it as a product that could be sold; add playlists, Next-up settings, incremental scan, crash reports, smoother UI. | Owner feedback on crash, slow first index, missing Telegram, missing playlists and queue rules. He later still asked for test APKs and GitHub Releases so he could test on the phone — current practice is to publish a signed build when a version is ready for him to test. |
| 2026-11-15 | Firebase Crashlytics only in `gms`, opt-in, off by default; foss stays Google-free. Project `nava-music-player`. | Owner asked for crash/error visibility; foss/F-Droid constraint. |
| 2026-11-16 | Native Kotlin, not bit/Blazor Hybrid, for this app. | Background playback, MediaSession, performance, APK size, F-Droid, closer Swift mapping. |
| 2026-11-16 | Use skills from the owner's ai-skills-library whenever they help, without asking each time. Cursor work uses grok-4.7 only, not fast, 256k or 500k context. | Standing owner rule. |
| 2026-11-16–17 | Product defaults in the table in §3.4 (free; GitHub only; separate search button; keep `#1DB954`; pinned folders first; lyrics offline+online in Settings; QR sign-in; minSdk 26; no extra languages yet). | Owner answers to the 0.8.0 questionnaire. |
| 2026-11-16–17 | Use Shizuku (optional, no root) to read Telegram's protected download directory (`Android/media/...`), which ordinary SAF cannot open on modern Android. Classify Telegram songs from file tags, not file names. | Owner agreed he wanted something like Shizuku, and wanted tidy professional grouping. |
| 2026-11-17 | Hide Telegram sign-in in 0.8.1+. Priority: on-device Telegram music, correctness, and speed; UI polish last. | Owner after 0.8.0 device test: login was failing; downloaded Telegram music and performance mattered more. |
| 2026-11-17–19 | Publish signed arm64 + universal APKs on **GitHub Releases** of this private repo, with SHA-256 sums and GPL credit, so the owner can sideload and update in place. | Owner explicitly asked to download the latest build from GitHub and test on the phone. This qualifies the older "annotated tags only, no public GitHub Releases" line still present in some rule files. |
| 2026-11-18 | During 0.8.2, day-to-day coding on the maintainer PC used free CLIs (OpenCode, Kilo, Cline, Crush, Aider) through FreeLLMAPI, not Cursor, to save Cursor quota. Shared rules live in `docs/ai/AGENT_CORE.md`. | Owner asked to continue development with those CLIs and not use Cursor for that stretch. |
| 2026-11-19 | 0.8.4 shipped as Latest after 0.8.3 left gaps (including search Recently picked merge issues and a weak baseline profile). Cover and notification-open bugs were gated on tests. | Owner insisted the new version should go out only when the discussed problems were actually fixed, without waiting on him for each step. |
| 2026-11-21 | Collect 0.8.5 items until the owner says «تموم شد»; do not start the build before that. | Owner: «همه مواردو میگم جمع آوری کن تو نسخه بعدی حل یا اضافه کن هر موقع تموم شد میگم تموم شد». |
| 2026-11-23 | **Current workflow.** The GramMusic Android agent is the **single owner** of Nava: it reviews and merges everything to `master`, shows builds to the user, takes his bug reports, and dispatches tasks on demand to free workers on his PC (OpenClaw, Hermes, and the CLIs on FreeLLMAPI) on **separate branches**. Heavy or architecture work goes to Cursor grok-4.7. No autonomous night schedules. | Owner rejected the nightly-worker plan and said all Nava merge/test/feedback should go through the GramMusic Android agent. |

---

## 7. Version and release history

Dates below follow `CHANGELOG.md`. GitHub Release pages: [releases](https://github.com/SirTypeOfficial/nava-player/releases). Prefer the `gms` `arm64-v8a` APK on the owner's phone; use `universal` if that does not install. Each release must be signed with the same key so it updates in place.

| Version | Date | What it brought |
|---|---|---|
| 0.1.0 | 2026-10-27 | First usable app: local library, mini player, Now Playing, queue, background MediaSession, English/Persian, KMP module skeleton, foss/gms, minSdk 26. No covers, no search, no settings, no Telegram yet. |
| 0.2.0 | 2026-10-27 | Album art, search with Persian/Arabic folding, duplicate hide switch, first small signed APK for the POCO. |
| 0.3.0 | 2026-10-27 | Theme engine (light/dark/system, AMOLED, palettes, Material You, colors from cover). First serious device test: crash on first launch, slow full index, Telegram not loading. |
| 0.4.0 | 2026-10-28 | First-launch crash/freeze fix (scan off the main thread), incremental scan, queue/playlists foundations, Firebase in gms, Telegram sign-in and chat import through official TDLib with keys stored in the Android Keystore. |
| 0.5.0 | 2026-10-28 | Home tab (jump back in, recently played/most played/added, favorites), Paging 3, sleep timer, crossfade, ReplayGain tags, broader audio and folder settings. |
| 0.6.0 | 2026-10-28 | Reuse of Telegram downloads already on disk, store listing text, draft F-Droid notes, widget, Android Auto, offline lyrics (LRC/tags), baseline profile, accessibility and release checks, privacy policy, ReplayGain for untagged files, dark-first Nava preset. |
| 0.6.1 | 2026-10-28 | Release builds carry Telegram keys from `~/.nava-keys/telegram.properties`; sign-in starts at the phone number. |
| 0.7.0 | 2026-10-29 (Release published mid-November when the owner asked to download from GitHub) | Folders tab, hide folder/song, Telegram groups in Folders, sort-by-folder, redesigned Home/Search/Settings, default dark theme, better duplicate hiding, real titles in the notification. Universal APK failed to install on his phone over a clean 0.6 install; arm64 worked. Telegram SAF could not see `Android/media` downloads — this led to Shizuku. |
| 0.8.0 | 2026-11-17 | Octave-inspired UI (Now Playing, queue, Home, Library, glass bar), Shizuku, QR sign-in, pin folders, swipe actions, lyrics LRCLIB option, settings search, context sheet, launcher shortcuts, many navigation helpers. Emulator checklist passed after a cover-art false alarm. Device test found Sources crash, failed Telegram login, Shizuku "0 songs", wrong folders under Telegram, and performance issues. |
| 0.8.1 | 2026-11-17 | Home/Library information architecture as specified; Telegram sign-in hidden; title cleanup; progressive scan; Sources crash and several UI bugs fixed. Shizuku still needed on-device confirmation. |
| 0.8.2 | 2026-11-19 | Faster paged/incremental scan and next/previous; Shizuku fork paths; Telegram folder grant no longer aborts the rest of the library scan; folder long-press menu; swipe down to close the full player. Tool rules for the free CLIs landed in the same period (PR #76). Search "Recently picked" and some NUL-in-filename work slipped. |
| 0.8.3 | 2026-11-19 | Library rows: Recently played, Recently added, Most played (up to 1,000). Scroll/jank work on Search, Library, Settings, Folders. A `v0.8.3` tag was also pushed earlier on a weaker build; treat the changelog/release notes as the description of the intended 0.8.3 content. |
| 0.8.4 | 2026-11-19 | **Current Latest.** Recently picked in Search (played songs, not typed queries); empty subtitle instead of "Unknown artist"; fewer full rescans; baseline profile. Fixes: playing song's own cover on mini player, notification, lock screen, and widget; tapping the notification opens the full player; huge/damaged covers must not OOM; Telegram helper must not stay running after Nava is closed. |
| 0.8.5 | not started | Backlog in §3.2. Start only after «تموم شد». |

---

## 8. Known issues and user-reported bugs

Status after the 0.8.4 device-test conversation (21 November 2026). Items 4–5, 7, 9, 11 in the 0.8.5 backlog are the open functional bugs. Item 4 is also a quality requirement, not only a bug.

| Issue | Status |
|---|---|
| Full player / mini player / Home do not follow auto-advance (notification is correct) | Open — 0.8.5 #7, high priority |
| Recently played / Most played miss plays at random | Open — 0.8.5 #9, likely same root cause |
| Next up setting not applied | Open — 0.8.5 #11 |
| First launch / index very slow; jank remains after index | Open — 0.8.5 #4; has been worked in 0.8.1–0.8.4 and is still not good enough on his phone |
| Mini player swipe: missing cover and transport buttons; swipe next/prev not finished | Open — 0.8.5 #5 (feature + bugs) |
| Blank Recently played tile `mp3_89111` | Open — check with 0.8.5 #7 |
| Telegram on-device via Shizuku ("Connected — 0 songs", Sources crash, grant killing the rest of the library) | Iterated in 0.8.1–0.8.4; **uncertain** whether it is solid on his phone after 0.8.4. Confirm on device. |
| Hidden Telegram sign-in (phone/QR failure was reported on 0.8.0) | Sign-in UI intentionally hidden; code remains. Revisit when on-device downloads are reliable. |
| Universal APK install failed on a clean install at 0.7.0 | arm64 is the recommended APK; universal is fallback. **Uncertain** if universal installs cleanly now. |
| Search history / Recently picked incomplete in 0.8.2–0.8.3 (including an unmerged PR at one point) | 0.8.4 shipped Recently picked for **played** search results (remove one, clear all). Typed-query history is a different feature; **uncertain** if the owner still wants typed query history. |
| Baseline profile sometimes shipped empty/seed-only | Recurring build issue; 0.8.4 claims a generated profile. Verify if first-open jank remains. |
| GPL license text on the 0.8.1 and 0.8.2 GitHub Release notes was wrong (said GPL-2.0) | Flagged to be corrected to GPL-3.0-or-later to match LICENSE. **Uncertain** whether those two notes were edited. |

---

## 9. Quality bar

Before a worker marks a PR ready, and before the GramMusic Android agent merges to `master`:

- Follow standing rules in `AGENTS.md` and `docs/ai/AGENT_CORE.md`.
- SPDX `GPL-3.0-or-later` on every source file; keep the grammusic-ios / @Haskeptic credit; never the GramMusic brand.
- No secrets in the diff or in logs.
- Unit tests for the change; for regressions in playback transitions, Next up, and play-count recording, tests are mandatory (0.8.5).
- Lint: 0 errors on app, player, telegram.
- foss stays Google-free (`verifyFossGoogleFree`, `FossManifestTest`).
- Merge/agent gate from the repo root (PowerShell):

```text
.\gradlew.bat check --console=plain
.\gradlew.bat :android:app:assembleGmsDebug --console=plain
```

Full release gate:

```text
.\gradlew.bat testAndroidHostTest testDebugUnitTest :android:app:testFossDebugUnitTest :android:app:testGmsDebugUnitTest :android:app:assembleFossDebug :android:app:assembleGmsDebug :android:app:lintFossDebug :android:player:lintDebug :android:telegram:lintDebug :android:app:verifyFossGoogleFree --console=plain
```

- Do not claim done without real command output.
- English and Persian strings together; RTL is first-class.
- No database or heavy I/O on the main thread.
- Performance work should be measured when possible (Macrobenchmark / baseline profile / timings on the owner's device).
- A version is published for the owner to test only when the agreed items are implemented and tests actually pass — not when a changelog merely claims they are done.

---

## 10. Conventions

- One feature per branch and worktree, usually under `D:\Dev\...`. Conventional Commits with a body. One PR per milestone or focused ticket.
- Do not use `gh pr merge --delete-branch` (it has removed local worktrees). Delete only the remote branch. No force-push without the owner's confirmation; rebased work goes to a new `-final` branch name.
- Every PR updates `CHANGELOG.md` `[Unreleased]`, and should keep `docs/PROGRESS.md` and `docs/ROADMAP.md` honest.
- Free-CLI protocol (weak models): RESTATE → LOCATE → PLAN → EDIT → VERIFY → REPORT. Small diffs; at most two fix rounds unless the dispatching agent says otherwise.
- Do not delete pre-existing files, SDKs, Docker/WSL data, other projects, or old worktrees on the maintainer PC.
- The branch `feat/m4-telegram` is leftover; do not delete it unless the owner clearly agrees.
- Architecture module names in `docs/architecture/` win over skill path aliases. Skill map: `docs/SKILLS.md`.
- Design: dark-first, green accent unless the owner picks a new color, pinned folders first on Home, no unsolicited UI redesign.

---

## 11. How work flows now (23 November 2026)

**The GramMusic Android Grok Bot agent** (chat/agent id `a54541b8-3c79-460b-8d43-90cd39655d19`) is the **single owner** of Nava.

It:

1. Takes feature requests and bug reports from the owner (often with screenshots from the POCO).
2. Turns them into precise tasks and dispatches them, on demand only, to free workers on the maintainer PC: OpenClaw, Hermes Agent, and the CLIs (OpenCode, Kilo, Cline, Crush, Aider) using free models through the local FreeLLMAPI proxy (`http://127.0.0.1:31415/v1`).
3. Requires those workers to work on **separate branches**, never on `master` directly, and never to merge, publish a release, or force-push.
4. Reviews every PR (correctness, security, performance, tests, license, secrets) and **merges to `master` itself**.
5. Builds or requests signed APKs, publishes GitHub Releases when the owner should test, and shows him the links.
6. Sends heavy architecture, large refactors, security-sensitive work, and final review to **Cursor grok-4.7** (not fast). Grok Bot itself remains the coordinator.

Workers must read this file first, then `docs/ai/AGENT_CORE.md`. They must not invent requirements that are not here or in a dispatch note.

This workflow **qualifies** the 18 November 2026 note in `AGENTS.md` that "Cursor is not used for this repo." Cursor is not the default coding tool; free CLIs do ordinary tickets. Cursor grok-4.7 is allowed for heavy work, as the owner restated on 23 November 2026.

There is **no** standing nightly job. If a build or Gradle job is already running, or the machine is short on RAM, a worker should skip or wait rather than fight other agents.

---

## 12. Glossary

| Term | Meaning |
|---|---|
| Nava | This Android app (`io.github.sirtypeofficial.nava`). |
| GramMusic / grammusic-ios | The upstream iOS app by @Haskeptic. Inspiration and algorithm source only; not the product name. |
| GramMusic Android agent | The Grok Bot agent that owns this repo (see §11). |
| TDLib | Official Telegram database library. The only allowed Telegram integration. |
| Shizuku | Optional companion app that grants elevated file access without root, used to read Telegram's `Android/media` downloads. |
| foss / gms | Product flavors: foss is Google-free; gms may include opt-in Crashlytics. |
| Next up | Setting that decides which songs follow when the user plays a track from a list, folder, album, search, or the whole library. |
| Recently picked | Songs the user chose from Search (played from results), not typed query strings. |
| FreeLLMAPI | Local OpenAI-compatible proxy on the maintainer PC for free models used by the CLIs / OpenClaw / Hermes. |
| Octave | A third-party streaming UI studied as a visual reference only; not a backend for Nava. |
| `~/.nava-keys/` | Out-of-repo secrets: upload keystore, Telegram build keys, google-services.json. Never commit. |
| `feat/m4-telegram` | Obsolete git branch. Leave it unless the owner approves deletion. |

---

## 13. Gaps and contradictions the owner should confirm

1. **App name.** README still says Nava is a temporary name. Is Nava now final?
2. **Contacting @Haskeptic / grammusic@proton.me** about an official Android collaboration was proposed at the start and never answered.
3. **Nava Wrapped** milestone (after 1.0 was only a recommendation).
4. **Telegram sign-in UI.** Hidden since 0.8.1 by request. When should phone/QR sign-in be shown again?
5. **Shizuku / on-device Telegram after 0.8.4.** Still needs a clear yes/no from his phone.
6. **Typed search history** vs Recently picked (played songs). 0.8.4 implemented the latter. Does he still want typed-query history?
7. **Release-notes license typo** on GitHub for 0.8.1 and 0.8.2 (GPL-2.0 vs GPL-3.0-or-later).
8. **Stale lines in older docs.** `PRODUCT_SPEC.fa.md` §14 still lists LRCLIB as out of scope; §15 still lists questions he already answered. `AGENTS.md` and `.cursor/rules/00-nava-core.mdc` still say "no public GitHub Releases" and (in AGENTS.md) that Cursor is not used. This memory file is the override until those sentences are fully rewritten.
9. **Instagram story export** and other iOS-only GramMusic features not requested here.
10. **0.8.3 tag history.** A tag was pushed on a weaker build before the intended 0.8.3 content. Confirm that GitHub's Latest pointer on 0.8.4 is the only build people should install.

When any of these is decided, append it to §6 and, if needed, update the stale sentence in the other doc in the same PR.
