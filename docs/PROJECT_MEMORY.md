# Nava project memory

This is the durable project memory for **Nava**, the Android music player in [SirTypeOfficial/nava-player](https://github.com/SirTypeOfficial/nava-player) (private, default branch `master`). **Never change the repository visibility.**

Agents and tools must read this file at the start of a Nava session, then follow the standing rules in [AGENTS.md](../AGENTS.md) and [docs/ai/AGENT_CORE.md](ai/AGENT_CORE.md). **Do not duplicate this document.** When a decision is made, append a dated entry to the [decision log](#6-key-decisions-log) in the same pull request as the change.

**Standing rule (top):** Future development follows **only MohammadReza's own stated requests**. No agent or worker may start unrequested or unusual work, invent features, or go beyond a dispatch note and this file.

Compiled on 23 November 2026 (Asia/Tehran) from the GramMusic Android Grok Bot conversation (agent id `a54541b8-3c79-460b-8d43-90cd39655d19`, owner messages t0u–t114u), the 0.8.5 backlog, the repository docs and `CHANGELOG.md`, and verified release facts. Owner quotes are his. Items reported only by the Primary agent, and not yet said by him in this chat, are marked **reported via Primary**. Items not clearly settled are marked **uncertain**. Nothing below is invented.

Related documents (source of detail, not a second memory):

- Product screens and defaults (Persian): [docs/PRODUCT_SPEC.fa.md](PRODUCT_SPEC.fa.md) — still useful, but parts of §§14–15 are stale; this file wins on later decisions.
- Handbook, plan, architecture, screen specs, algorithms: [README.md](../README.md) documentation tables.
- Feature status by version: [CHANGELOG.md](../CHANGELOG.md), [docs/ROADMAP.md](ROADMAP.md), [docs/PROGRESS.md](PROGRESS.md).
- Telegram download reuse: [docs/specs/telegram-downloads-reuse.md](specs/telegram-downloads-reuse.md).
- ADRs: [docs/adr/](adr/).

---

## 1. Vision and goal

Nava is a professional Android music player for **music the user already has**: files on the phone, and audio already downloaded by Telegram on the phone, shown in **one library**. It never downloads (or re-downloads) music. It is an independent program inspired by the open-source iOS app [GramMusic](https://github.com/TheMalenia/grammusic-ios) (Swift, GPL-2.0-or-later from commit `8eb5080` onward; author @Haskeptic). Nava must have **feature parity with that source plus extra features**, and it must feel like a product someone would pay for: fast, reliable, and polished.

Opening ask (27 October 2026 / restated as 15 November in some recaps; exact words, t2u): «میخوام یه موزیک player خفن اندروید داشته باشم که هم از telegram و هم لوکال با قابلیت مخفی کردن duplicate ها و .... همه قابلیت های ممکن رو میخوام پشتیبانی از چند تم به همراه آینده نگری برای توسعه برای ios» — *I want a great Android music player for both Telegram and local, with hiding duplicates, every capability we can support, several themes, and foresight for later iOS development.*

After testing 0.3.0 (t15u): «میخوام خیلی ایدئال به این برنامه نگاه کنی و چشم انترپرایز بهش داشته باشی و فرض کنی که قراره این برنامه رو بفروشیم باید واقعا ارزش خرید داشته باشه» — *Look at it ideally, with an enterprise eye, as if we will sell it; it has to be worth buying.*

He also asked for a clean, forward-looking architecture (t5u) and, later, a version so complete that later work is ordinary updates, not rebuilds (t95u): «یه نسخه خیلی خیلی عمیق و کامل» that he can actually use daily.

Working name: **Nava**. Application id: `io.github.sirtypeofficial.nava`. README still calls the name temporary. On 23 November 2026 he answered that the final public name is **not confirmed**; keep Nava as the working name until he decides.

Nava is not affiliated with Telegram or with the GramMusic brand. It must never use the GramMusic name, logo, or branding. Credit grammusic-ios and @Haskeptic in the README and About. Contacting the GramMusic author about an official collaboration is **not needed for now** (23 November 2026).

---

## 2. Target users

- **Primary user today:** MohammadReza Vazifeh (SirTypeOfficial), in Shiraz. Daily driver is a POCO X6 Pro (arm64). His library is large (he has reported more than six thousand tracks, t113u; earlier device reports included about 8,643 indexed songs and around 30 GB of official-Telegram downloads, t59u). He tests signed APKs from GitHub Releases on that phone and reports bugs with screenshots. Prefer the `gms` `arm64-v8a` APK on that phone; `universal` failed to install for him at 0.7.0 (t59u, t74u).
- **Intended later audience:** Android users who want a serious offline player that also understands Telegram downloads and (when they choose to sign in, later) their Telegram audio library. English and Persian (RTL) are first-class. Other languages are deferred (t54u).
- **Distribution today:** free, GitHub Releases only, repository stays private until the owner says otherwise. Google Play and F-Droid are planned later (a draft F-Droid recipe exists; it has not been submitted). Shizuku, used for access to Telegram's protected download folder, is free.

---

## 3. Feature requirements

Status is relative to **Nava 0.8.4** (current Latest; see §7) plus owner feedback after that build. "Done" means shipped in a released version according to `CHANGELOG.md` and the conversation. The 0.8.5 backlog must **not** be started until the owner says «تموم شد» (*I'm done [listing items]*, t101u).

Turn ids such as `t15u` are owner messages in the GramMusic Android chat.

### 3.1 Done (shipped)

- Local library: MediaStore scan, Songs / Albums / Artists, album art, English + Persian (RTL), Persian/Arabic letter folding (ي/ی, ك/ک).
- Background playback: Media3 `MediaSessionService`, notification, lock screen, seek, shuffle, repeat. He is happy with system / Dynamic Island-style notification integration (t87u) — do not redesign that.
- Mini player and full Now Playing, queue sheet, gapless playback, optional crossfade, ReplayGain, equalizer, skip silence, speed/pitch.
- Search over songs, albums, and artists (no hard 100-result cap). The bottom Search control is a **separate button**, like Octave, not a fourth tab (t54u). Tapping it should open search and the keyboard immediately, with no extra landing screen (t60u). Playing a result records **Recently picked**, which is a Library row (t107u). Search does not show those picks or browse tiles. A submitted query (Enter or the keyboard Search key) is stored in a separate query history and shown as a suggestion. Per-keystroke history must not return (t60u). 0.9.0 owner note 12 supersedes the 0.8.4 choice to hide typed-query history on this screen (t84u).
- Duplicate detection (L1–L3) and a persisted "Hide duplicates" switch; preferred copy per group. Recently played and Most played must not list the same song twice (t31u).
- Theme engine: light / dark / system, AMOLED black, palettes and accents, Material You on Android 12+, optional colors from cover art. Default is dark-first with green accent `#1DB954` (kept for now at the owner's request, t54u). After 0.8.0 he asked to **stop focusing on visual redesign** and put performance and correctness first (t75u, t87u). Do not drive a new visual redesign unless he asks.
- Playlists: create, edit, reorder, favorites / Liked Songs, M3U import/export. Smart shelves and Library index rows: Recently played, Most played, Recently added (full lists, cap about 1,000, newest or most-played first), plus related Home shelves (favorites, top artists, "not heard in a while", and similar). These Library rows sit with Songs / Albums / Telegram as indexed lists, not only as Home shelves (t15u, t94u).
- Queue / "Next up" *setting exists*: Same list, Same folder, Same album, File name order, Whole library — **but the owner reported on 21 November 2026 that this setting is not actually honored** (t85u, t112u; see §3.2 item 11 and §8).
- Sleep timer (including fade and "end of current track"); survives process death.
- Home, Library, and Folders as designed in 0.8.0–0.8.1: Continue listening, pinned folders first on Home (t54u), Telegram / on-device "new" shelves, empty-library scan card. Re-tapping the Library tab must return to the Library root; the user must not need the top Back button for that (t59u). Home must remain visible after switching away and back, including after a force-stop and relaunch (t76u, t79u).
- Folders tab: name, parent path, song count, covers, sort-by-folder alongside album/playlist sorts (t31u), play/shuffle in file-name order, hide folder or song and exclude from the index (t32u). Long-press menu (0.8.2 / t85u): Play, Shuffle, Pin, Hide, Exclude from scan, Folder settings, add to home screen. Optional launcher shortcuts for the top pinned folders (t50u, t85u).
- Go to folder of the playing song, and a control that jumps back to the now-playing row while scrolling a large folder (t50u).
- Pin a folder as a playlist / pin folders (t50u). Swipe-right to pin/unpin on the Folders list is in the 0.8.5 backlog, not shipped as specified.
- Telegram: official TDLib only (pinned in `docs/TDLIB_VERSION.md`, 1.8.69). Reuse files already downloaded by official Telegram (he uses the official app, t60u) and forks (Telegram X, Plus, Nekogram, and others); **never download them again** (t24u, t34u, t59u). Matching: file name + exact size + duration/title/performer; head hash as tie-breaker. Shizuku access to Telegram's protected folders. Grouping by chat/channel and by embedded tags (title, artist, album, cover), not by ugly Telegram file names; untagged tracks in a separate no-info section (t62u). **On-device Telegram via Shizuku is still not working correctly in 0.8.4** (owner, 23 November 2026; see §8).
- Telegram **sign-in stays commented out in code and hidden in the UI** since 0.8.1 (t72u, t75u): do not delete the code; do not show phone, QR, custom API keys, or chat selection in this version. Re-showing the sign-in screen comes **later, after other priorities** (23 November 2026). Built-in api_id/api_hash come from `~/.nava-keys/telegram.properties` at build time, never from the git repo. Entering API codes in the app is not acceptable primary UX (t29u); the runtime credential screen is an advanced override only.
- Promo text (@handles, site names, Telegram ads) is stripped from displayed titles/artists/albums; files and stored tags are not rewritten. Garbled or wrong metadata display was reported (t72u) and must stay fixed. Songs with no artist show an **empty subtitle**, not "Unknown artist".
- Lyrics: sidecar `.lrc` and tags, plus Settings choice **Offline only** or **Offline + online (LRCLIB)**. Online is used only when the device has no lyrics; results are cached; LRCLIB is credited. (This supersedes an earlier "offline only" default and a stale "out of scope" line in PRODUCT_SPEC §14; t54u.)
- Widget (Now Playing), Android Auto browse/search, TalkBack/accessibility work, privacy policy in Settings and `docs/PRIVACY.md`.
- Incremental / paged library scan; songs already found can play while the first scan continues — even a single scanned song must be visible and playable (t72u); baseline profile for faster first open (quality of the generated profile has been uneven).
- Swipe actions on song rows (like / queue / play next / hide), context sheet, Settings search.
- Full player: swipe down **anywhere**, including from the song title, to collapse — not only from the top edge (t88u, shipped 0.8.2).
- Playback resume: after the app is closed and opened again, Play continues from the same position (t80u; owner confirmed this was working, t89u).
- foss / gms flavors: foss has no Google/Firebase/Play/ML Kit (`verifyFossGoogleFree`). gms has Firebase Crashlytics only, opt-in, off by default. Project id: `nava-music-player` (display name Nava Player). Config lives only in `~/.nava-keys/`.
- Release signing key lives only in `~/.nava-keys/`; every update must use the same upload key so it updates in place (t16u). arm64-v8a and universal signed APKs are published for the owner to install over the previous build.
- Playing track's **own cover** on the mini player, notification, lock screen, and widget; fall back to the album cover only when the track has none (t98u, shipped 0.8.4).
- Tapping the media notification opens the app on the **Now Playing** screen (t98u, shipped 0.8.4).
- Hostile metadata must not crash the app: no song name or tag may crash or break Nava (t93u). Huge or damaged covers must not OOM.

### 3.2 In progress / blocked on the owner (0.8.5 backlog)

Collected 21 November 2026 (Asia/Tehran) from the owner's device test of 0.8.4 (t101u–t114u). The GramMusic Android agent must not start this work until he says «تموم شد». All twelve items were accepted for 0.8.5 (t114u asked whether they can all land in the next version; the answer was yes). The computer must be on for the build.

1. Folder detail header: song count + total duration (t102u).
2. Folder detail: right-side alphabet fast-scroller showing **only** letters that exist among those songs (including Persian letters) (t102u, t103u).
3. The same filtered alphabet scroller on the Folders list (letters that folder names start with) (t104u).
4. Performance: first launch and indexing are still very slow; after indexing it is faster but jank is still clearly felt. Optimize both (t102u, and earlier t59u, t86u, t87u, t95u). First-tap jank on Settings, Search, Library, and Folders scroll should be reduced, including by caching so the UI does not query heavily on every tap (t95u). Skip-next delay should be reduced (t87u). Complete removal of slowness cannot be promised in advance; this round will use the debug log and numbers from his phone.
5. Mini player swipe: left = next, right = previous (t105u, t106u); smooth animation with the incoming cover; snap back if the swipe is partial. Bugs while swiping: cover disappears (t105u); play/next buttons disappear (t106u).
6. Library: a **Recently picked** row and its own page, alongside Recently played and Most played, using the same items as Search's Recently picked (t107u).
7. **Bug:** when a track ends and auto-advances, the full player, mini player, and Home "Continue listening" stay on the old track (seek bar stuck at the end) while the notification correctly shows the next track (t108u). UI must observe media-item transitions. Also check a blank Recently played tile named `mp3_89111` (no cover/name).
8. Full player: swipe up from the bottom opens the play queue (bottom sheet); swipe down closes it (t109u). The Queue button stays.
9. **Bug:** Recently played and Most played are unreliable — a newly played track is sometimes not recorded (t110u). Likely the same root cause as item 7 (missed transition events, including auto-advance and notification skip). Every play must be recorded, latest first, with live-updating counts, and covered by tests. Lists must not show duplicate rows of the same song (t31u).
10. Folders list: swipe right toggles pin/unpin (pinned folders on top, pin icon, persisted) (t111u). Swipe left: no action.
11. **Bug:** Settings > Playback > "Next up" (Same list / Same folder / Same album / File name order / Whole library) is not honored (t85u, t112u). The queue must be built from the selected mode at play time, with a test per mode.
12. In-app Debug log (Settings) (t113u): only errors, crashes, and targeted diagnostics for recurring bugs (track-transition/UI sync, Recently/Most played, Next up, cover loading). **No** per-song index or play logs (library is 6,000+ songs). Compact coded lines (for example `E 18:34 PLR01 queue empty`), ~200-line ring buffer, dedupe repeats with a count, Copy-all and Clear, no secrets or unnecessary paths, persisted across a crash.

### 3.3 Planned (spoken, not in 0.8.5)

- Bring the product to a state where he can **use it daily** and later versions are updates, not rebuilds (t95u). Prefer each test build to include **every feature already discussed**, not a thin slice (t62u, t63u). Time to ship does not matter if the release is incomplete.
- Google Play after a later milestone (t54u: «فعلا فقط گیت» — *for now only GitHub*). F-Droid when the foss flavor is ready to submit.
- **Nava Wrapped** (annual on-device listening summary, like Spotify Wrapped, no network). Still wanted, **later, at lower priority** (t54u and 23 November 2026). Not in 0.8.5.
- Future iOS client through the Kotlin Multiplatform `shared/` module (logic in `commonMain`). Not started.
- A later desktop/web client on the bit/Blazor stack was left as an option and is **not** this app (see §6).
- Re-showing Telegram phone/QR sign-in: **later, after other priorities** (23 November 2026). Until then, sign-in stays commented out and hidden.
- Contacting the GramMusic author: **not needed for now** (23 November 2026).

### 3.4 Owner product defaults (answered 17 November 2026, t54u)

| Question | Owner answer |
|---|---|
| Revenue | Free for now |
| Play / F-Droid vs GitHub | GitHub only for now |
| Search control | Separate round button, like Octave |
| Accent color | Keep green `#1DB954` for now |
| Pinned folders on Home | Always the first Home shelf |
| Lyrics | Both offline and online, selectable in Settings («هر دو قابل انتخاب در تنظیمات») |
| Telegram QR sign-in | Yes (implemented in 0.8.0; UI currently hidden / code commented out) |
| minSdk | Stay at 26 (Android 8) |
| Extra 1.0 languages (Arabic, Russian, Spanish) | No for now; make current features work |
| Delete branch `feat/m4-telegram` | He did not know what it was; do **not** delete or otherwise touch it without a later yes |
| App name "Nava" | Working name only until he confirms a final public name (23 November 2026) |
| Nava Wrapped | Wanted later, lower priority (23 November 2026) |
| Contact GramMusic author | Not needed for now (23 November 2026) |

### 3.5 Other standing product rules from his messages

These are still in force even when they already have a shipped attempt:

- No online streaming catalogue. Octave (music.octavestreaming.com) is a **UI reference only**, not a backend (t46u). No Apple Music / Deezer / Last.fm / Discord login as a product feature.
- Official Telegram downloads must be discoverable **without signing in** (t59u, t72u).
- Folder include/exclude belongs in Settings (or a clear folder action menu), not a cluttered raw-path UI; users should not have to paste API codes as normal setup (t29u).
- Favorite / like animation must play correctly (t72u).
- After granting storage permission, the app must actually request what it needs and show scan progress; after clear-data it must not stall in an endless scan with nothing playable (t72u).
- Granting the Telegram folder / Shizuku path must **not** abort scanning of the rest of the library (t83u).
- All settings on the Settings screen, including Next up, must actually work (t85u).
- First-open and large-library indexing must be optimized; after index, first-tap and first-scroll jank (Settings, Search, Library, Folders) must still be improved (t86u, t95u, t102u).
- Production-grade coding, all tests passing, no crash from any song name or metadata (t93u, t95u, t97u).

---

## 4. Non-goals

Unless the owner later asks otherwise:

- No GramMusic name, logo, or brand.
- No unofficial Telegram protocol, scraping, or third-party Telegram SDKs. Official TDLib only.
- Never download or re-download a track that is already on the device (Telegram or local).
- No online streaming catalogue, radio, "New" storefront, or third-party streaming backends.
- No Telegram messaging features (send, join, report, block).
- No analytics product in foss; no Crashlytics without explicit opt-in in gms.
- No `MANAGE_EXTERNAL_STORAGE`; no automatic deletion of the user's files.
- No AI-generated playlists (not requested).
- Instagram story export exists in grammusic-ios; it has **not** been requested for Nava.
- Do not make the GitHub repository public without the owner's approval. Never change visibility.
- Do not start unrequested or unusual work. Do not invent requirements.
- Do not run autonomous nightly workers against Nava. **Reported via Primary, 23 November 2026:** he rejected a nightly-worker plan. Workers run only when the GramMusic Android agent dispatches a task.
- Never Claude models, and never `auto`, `fusion`, `free-router`, or `kilo-auto` routers. Never Cursor "fast" / Auto. **Nava: no Cursor models/cloud agents; free models via FreeLLMAPI only (confirmed by owner Nov 23, 2026).**
- Do not print or commit secrets (keystores, `local.properties`, `google-services.json`, `telegram.properties`, api_id/api_hash, TDLib `.so`, generated `TdApi.java`).
- Do not edit, delete, rename, `@Ignore`, or weaken pre-written tests unless a task explicitly lists that file under CHANGE (TEST GUARD).
- Do not touch branch `feat/m4-telegram`.

---

## 5. Architecture and stack

- **Language / UI:** Kotlin, Jetpack Compose, Material 3.
- **Playback:** Media3 / ExoPlayer, `MediaSessionService`, notifications and system media controls.
- **Shared core:** Kotlin Multiplatform modules under `shared/` (`commonMain` for domain, library, dedup, settings, lyrics parsing, repository interfaces). Android-specific playback, MediaStore, TDLib JNI, and UI live under `android/`. This is so a future iOS app can reuse the core. Platform types must not leak into shared APIs.
- **DI / data:** Koin, Room (KMP schema **version 9**, with migrations; schemas under `shared/database/schemas`), DataStore for settings, Coil for art.
- **Telegram:** official TDLib, version pinned in `docs/TDLIB_VERSION.md`. Built/reproduced outside the repo; `.so` and generated `TdApi.java` are not committed. Sign-in remains commented out / hidden.
- **Flavors:** `foss` and `gms` as in §3.1.
- **minSdk:** 26. Target/compile follow the project catalogs.
- **Build:** Gradle version catalog + `build-logic` convention plugins. Maintainer PC is Windows 11 (DESKTOP-KSKMRNC). SDK, Gradle caches, **AVD data**, and worktrees stay on drive **D** (`D:\Dev\...`). PowerShell 5: use `;`, not `&&`. UTF-8 without BOM.
- **Package / modules:** see [docs/architecture/overview.md](architecture/overview.md). That graph wins over skill aliases such as `app-android`.

Why this stack: it maps closely to the Swift/TDLib iOS source, supports background playback and MediaSession, keeps APK size and performance in range for a music player, and stays F-Droid-friendly in the foss flavor.

On 16 November 2026 the owner (via the primary Grok Bot chat) decided **against** building Nava on the bit platform (Blazor Hybrid / .NET MAUI). Native Kotlin was kept because background playback, MediaSession / notification controls, UI performance, APK size, F-Droid friendliness, and a closer mapping from the Swift source outweigh a shared C# codebase. bit remains an option later for a **separate** desktop/web client, not for this app.

---

## 6. Key decisions log

Append new entries at the bottom. Date is the owner's timezone (Asia/Tehran) unless a changelog date is cited.

| Date | Decision | Reason |
|---|---|---|
| 2026-10-27 | Independent Android app, later named Nava, package `io.github.sirtypeofficial.nava`. Do not use the GramMusic brand. License **GPL-3.0-or-later**. Credit grammusic-ios and @Haskeptic. Only consult iOS source from commit `8eb5080` onward. | Kickoff (t2u) plus GPL branding: the iOS name and logo cannot be used without the author's permission. LICENSE in the repo is GPL-3.0. |
| 2026-10-27 | Kotlin Multiplatform + Compose + Media3 + official TDLib, foss/gms flavors, minSdk 26. | Enables a later iOS port, official Telegram, and a Play-friendly and F-Droid-friendly split. |
| 2026-10-27 | Private repo `SirTypeOfficial/nava-player`, default branch `master`. The GramMusic Android agent merges its own PRs with conventional commits and must not wait for the owner to click merge. | Owner (t14u): «لطفاً اصلاً منتظر تأیید من برای پول ریکوست نمون، خودت کامیت کن» — *Do not wait for my PR approval; commit and manage GitHub yourself.* |
| 2026-10-27 | Do not publish the repository publicly without approval. Do not delete pre-existing tools or files on the maintainer PC (t13u). Signed release key created at `~/.nava-keys/` (backup on D:). | Needed for Play and for update continuity; losing the key blocks updates (t16u). Pre-existing PC software is for other projects. |
| 2026-10-27 | After 0.3.0 device test: treat it as a product that could be sold; add playlists, Next-up settings, incremental scan, crash reports, smoother UI. He later still asked for test APKs and GitHub Releases so he could test on the phone. | t15u, t22u, t55u. Current practice is to publish a signed build when a version is ready for him to test. |
| 2026-10-27 | Firebase Crashlytics only in `gms`, opt-in, off by default; foss stays Google-free. Project `nava-music-player`. | Owner asked for crash/error visibility (t15u); foss/F-Droid constraint. |
| 2026-10-28 / 2026-10-29 | Never re-download Telegram music already on the phone. Identify official Telegram downloads and show them in an organized library, without requiring sign-in. | t24u, t34u, t59u. This is a core product rule. |
| 2026-10-29 | Hide folder or song / exclude from the index. Sort by folder. Recently played / Most played must not contain duplicate rows. | t31u, t32u. |
| 2026-10-29 | No dangerous or unsafe commands on his PC. Do not change Windows system, security, Defender, firewall, registry, execution policy, or PATH; no admin elevation; no internet-piped scripts. Ask before any Windows feature change. Never delete pre-existing files, SDKs, Docker/WSL data, other projects, or old worktrees. | t43u and standing security rules. |
| 2026-10-29 | Octave is a UI/UX reference only. No online streaming in Nava for now; local + Telegram only. | t35u, t46u. |
| 2026-11-16 | Native Kotlin, not bit/Blazor Hybrid, for this app. | Background playback, MediaSession, performance, APK size, F-Droid, closer Swift mapping. |
| 2026-11-16 | Use skills from the owner's ai-skills-library whenever they help, without asking each time (one skill at a time, PR-based). | t8u, t56u, t61u. |
| 2026-11-16–17 | Product defaults in the table in §3.4. | t54u. |
| 2026-11-17 | Use Shizuku (optional, no root) to read Telegram's protected download directory, which ordinary SAF cannot open on modern Android. Classify Telegram songs from file tags, not file names. | t62u, t59u, t60u. He uses official Telegram. |
| 2026-11-17 | Hide Telegram sign-in (comment the code out, do not delete it) in 0.8.1+. Priority: on-device Telegram music, correctness, and speed; UI polish last. | t72u, t75u. Login was failing; downloaded Telegram music and performance mattered more. |
| 2026-11-17 | Publish signed arm64 + universal APKs on **GitHub Releases** of this private repo, with SHA-256 sums and GPL-3.0-or-later credit, so the owner can sideload and update in place. | t55u. This qualifies the older "annotated tags only, no public GitHub Releases" line. Releases stay on the **private** repo. |
| 2026-11-17 | Search saves **picked songs**, not each typed letter. Typed-query history may remain in code but commented out. Search button opens the keyboard immediately. Re-tapping Library returns to its root. Resume playback from the last position after process death. | t60u, t84u, t59u, t80u. |
| 2026-11-17–18 | When Cursor *was* still used, he required grok-4.7 only, not fast, 256k or 500k context (t5u, t16u, t52u), and no Claude/OpenAI inside Cursor. | Historical only. Superseded on 18 November 2026, and confirmed withdrawn on 23 November 2026: no Cursor models at all. |
| 2026-11-18 | **Standing coding rule:** do not use Cursor, the cursor-agent CLI, Cursor models, or cloud agents for Nava. Coding runs only with free CLIs on the maintainer PC (OpenCode, Kilo, Cline, Crush, Aider) and explicitly named free models through the local FreeLLMAPI proxy `http://127.0.0.1:31415/v1`. Give each tool its rules so even weak models can work (t90u). | t82u, t89u. Confirmed again by the owner on 23 November 2026. |
| 2026-11-18 | Model routing for those CLIs: default **nemotron-3-ultra-550b**; **codestral-2508** for Aider; **gemini-3.1-flash-lite** for long reading; **qwen3.8-27b** only for a single hard question; fallbacks in order **north-mini-code**, **dots3-note-preview**, **glm-4.7-flash**. Never Claude, and never `auto` / `fusion` / `free-router` / `kilo-auto` routers. | Standing operator rule recorded with the free-CLI workflow. |
| 2026-11-18 | Stop UI redesign; he likes the current design and OS/notification integration. Focus on performance (indexing, skip-next delay, first-tap jank) and correctness. Swipe down anywhere on Now Playing to collapse. Folder long-press actions. Granting Telegram access must not abort the rest of the scan. | t87u, t88u, t85u, t83u. |
| 2026-11-19 | Library indexed rows for Recently played, Recently added, and Most played (up to about 1,000). No song name or metadata may crash the app. All tests must actually pass. | t94u, t93u, t95u. |
| 2026-11-19 | 0.8.4 shipped as Latest after 0.8.3 left gaps. Cover and notification-open bugs were gated on tests. Do not wait on him with unnecessary questions: fix everything that is needed, publish only when tests truly pass, then report (t97u). He called earlier questions «بی جا». | t97u, t98u. |
| 2026-11-21 | Collect 0.8.5 items until the owner says «تموم شد»; do not start the build before that. | t101u: «همه مواردو میگم جمع آوری کن تو نسخه بعدی حل یا اضافه کن هر موقع تموم شد میگم تموم شد». |
| 2026-11-23 | Single-owner workflow: the GramMusic Android agent reviews and merges to `master`, shows him release APKs, takes bug reports, and dispatches on-demand tasks to free workers on his PC (OpenClaw, Hermes, and the CLIs on FreeLLMAPI) on separate branches. No autonomous night schedules. All Nava work is tracked through the GramMusic Android chat. | stated by owner to Primary Nov 23 (all Nava work tracked through GramMusic Android chat; no nightly workers). He skipped confirming this question in the GramMusic Android chat the same day; keep the workflow with this label. |
| 2026-11-23 | **Nava: no Cursor models/cloud agents; free models via FreeLLMAPI only (confirmed by owner Nov 23, 2026).** There is no grok-4.7 (or any Cursor-model) exception for heavy or architecture work. | Owner answered directly in the GramMusic Android chat, 23 November 2026, 08:06 Asia/Tehran. |
| 2026-11-23 | Future work follows only his stated requests; no agent or worker starts unrequested or unusual work. Name stays the working name "Nava" until he confirms a final name. Do not contact the GramMusic author for now. Nava Wrapped stays wanted, later, lower priority. Telegram sign-in UI stays hidden until later, after other priorities. Shizuku / on-device Telegram in 0.8.4 is **not** working correctly and is a known issue. | Relayed answers to §13 plus the explicit process rule, 23 November 2026. |
| 2026-11-26 | owner approved Cursor (grok-4.7-xhigh) for the 0.8.5 release only | Recorded during 0.8.5 release prep. This does not change the 2026-11-23 standing rule for any other work. |
| 2026-11-26 | **0.9.0:** Owner approved a major UI/UX redesign and Cursor with grok-4.7-xhigh for this release only. Default style is Immersive Audio. Palette and the nine runtime styles are specified in `docs/design/DESIGN_SYSTEM.md`. For 0.9.0 only, this supersedes the 2026-11-18 "stop UI redesign" decision and the 2026-11-23 "no Cursor" decision (including the same lines in `AGENTS.md`, `.cursor/rules/00-nava-core.mdc`, and `docs/ai/AGENT_CORE.md`). Telegram stays out of scope. `docs/ui/design-system.md` remains the description of the shipped 0.8 theme until implementation tasks migrate the code. | Owner approval for the 0.9.0 release (owner notes 8–10). Recorded 26 November 2026. |
| 2026-11-26 | **0.9.0 artist credits:** parse at read time (no Room migration). Strip a leading track index and site tags, split collaborations, and group the same artist under one id. A slash is not a separator (`AC/DC`). `Simon & Garfunkel` stays one artist. `&` splits every other pair. A side shorter than two letters is not split (`R & B`). Persian `و` splits only as its own word. | Owner notes 4/5 for 0.9.0. |
| 2026-11-26 | **0.9.0 Home:** Continue listening is a compact row with the song's cover. It is shown only while nothing is playing, and only when that song is still in the library. Pinned folders and Recently played are compact rows. Those sizes come from density tokens and stay at least 48dp tall. | Owner note 11. |
| 2026-11-26 | **0.9.0 Search:** the screen is a field, not a browse page. Submitted queries (Enter or the keyboard Search key) are a history separate from Recently picked, shown as suggestions with remove and clear. Per-keystroke history stays out. Playing a result still records Recently picked on the Library row. Search does not list picks or browse tiles. Results wait 200 ms and run off the main thread. The folded index is reused until the library changes. No Room migration: the existing folded columns stay the stored keys, and FTS is not added because a token index would miss the current contains-ranking and Persian fold. | Owner note 12. Supersedes the Search-screen half of the 0.8.4 "comment out typed-query history" choice (t84u). |
| 2026-11-26 | **0.9.0 artwork and startup:** a list cover is decoded at the row size. The full player and a full-bleed header decode a larger cover, capped at 512 px, and that size is part of the memory-cache key. The track's own embedded picture is still tried before the MediaStore thumbnail and the album picture. The debug log file is read off the main thread so `Application.onCreate` does not open it. Cold-start time and scroll jank stay operator measurements. | Owner notes 1 and 13. |
| 2026-11-26 | **0.9.0 Search overlay:** Search opens in place over the current screen. It is not a shell destination. The screen underneath stays composed, including its scroll. Back, the scrim, a tab change, and opening Now Playing close it. Playing a result still records Recently picked and leaves the overlay open. An album or artist result closes it and opens that page. The `search` route only opens the overlay over Home and then leaves the back stack. Suggestions are at most 8 submitted queries. Debug builds log `NavaSearch` query time. No Room FTS. | Owner note 12 follow-up. The earlier 0.9.0 Search row still holds for history, debounce, and the folded index. |
| 2026-11-26 | **0.9.0 release prep:** versionName 0.9.0, versionCode 15 on `rel/0.9.0`. Not published. The operator signs and runs `D:\Dev\nava-work\cursor-090\smoke-090.ps1`, which writes `C:\Users\MohammadReza\nava-out\0.9.0`. Search in that harness is the in-place overlay. | Release task T10. |

---

## 7. Version and release history

Dates below follow `CHANGELOG.md` unless a GitHub timestamp is given (those are converted to Asia/Tehran). GitHub Release pages: [releases](https://github.com/SirTypeOfficial/nava-player/releases). Prefer the `gms` `arm64-v8a` APK on the owner's phone; use `universal` if that does not install. Each release must be signed with the **same certificate** as 0.8.1–0.8.3 so it updates in place.

Current **Latest** is **v0.8.4**: `versionName` 0.8.4, `versionCode` **13**, git tag and `master` commit `e16483b9e3b04859fe9fe2fb50ea292d14dd92c5`. Published 20 November 2026, 03:51 Asia/Tehran (changelog date 19 November 2026).

**0.8.5** is prepared on branch `rel/0.8.5` (`versionName` 0.8.5, `versionCode` 14) and is not published yet. Signing and the GitHub Release stay with the operator. `libtdjni` is arm64-v8a only; Telegram features need the arm64-v8a or universal build.

**0.9.0** is prepared on branch `rel/0.9.0` (`versionName` 0.9.0, `versionCode` 15) and is not published yet. Signing and the GitHub Release stay with the operator. The emulator checklist is `D:\Dev\nava-work\cursor-090\smoke-090.ps1`.

The annotated tag **v0.8.3** points at commit `41c9cdc7df06b4510891d13d6f5df85aaa67cd2c`. There is **no GitHub Release** for v0.8.3. People should install 0.8.4 Latest only. That tag was pushed on a weaker build before the intended 0.8.3 content.

| Version | Date | What it brought |
|---|---|---|
| 0.1.0 | 2026-10-27 | First usable app: local library, mini player, Now Playing, queue, background MediaSession, English/Persian, KMP module skeleton, foss/gms, minSdk 26. No covers, no search, no settings, no Telegram yet. |
| 0.2.0 | 2026-10-27 | Album art, search with Persian/Arabic folding, duplicate hide switch, first small signed APK for the POCO. |
| 0.3.0 | 2026-10-27 | Theme engine (light/dark/system, AMOLED, palettes, Material You, colors from cover). First serious device test: crash on first launch, slow full index, Telegram not loading (t15u). |
| 0.4.0 | 2026-10-28 | First-launch crash/freeze fix (scan off the main thread), incremental scan, queue/playlists foundations, Firebase in gms, Telegram sign-in and chat import through official TDLib with keys stored in the Android Keystore. |
| 0.5.0 | 2026-10-28 | Home tab (jump back in, recently played/most played/added, favorites), Paging 3, sleep timer, crossfade, ReplayGain tags, broader audio and folder settings. |
| 0.6.0 | 2026-10-28 | Reuse of Telegram downloads already on disk, store listing text, draft F-Droid notes, widget, Android Auto, offline lyrics (LRC/tags), baseline profile, accessibility and release checks, privacy policy, ReplayGain for untagged files, dark-first Nava preset. |
| 0.6.1 | 2026-10-28 | Release builds carry Telegram keys from `~/.nava-keys/telegram.properties`; sign-in starts at the phone number. |
| 0.7.0 | 2026-10-29 (Release published mid-November when the owner asked to download from GitHub) | Folders tab, hide folder/song, Telegram groups in Folders, sort-by-folder, redesigned Home/Search/Settings, default dark theme, better duplicate hiding, real titles in the notification. Universal APK failed to install on his phone over a clean 0.6 install; arm64 worked (t59u). Telegram SAF could not see `Android/media` downloads — this led to Shizuku. |
| 0.8.0 | 2026-11-17 | Octave-inspired UI (Now Playing, queue, Home, Library, glass bar), Shizuku, QR sign-in, pin folders, swipe actions, lyrics LRCLIB option, settings search, context sheet, launcher shortcuts, many navigation helpers. Device test found Sources crash, failed Telegram login, Shizuku "0 songs", wrong folders under Telegram, Library-tab back issue, per-keystroke search history, and performance issues (t59u–t73u). |
| 0.8.1 | 2026-11-17 | Home/Library information architecture as specified; Telegram sign-in hidden / commented out; title cleanup; progressive scan; Sources crash and several UI bugs fixed. Shizuku still needed on-device confirmation. GitHub Release notes correctly say GPL-3.0-or-later. |
| 0.8.2 | 2026-11-19 | Faster paged/incremental scan and next/previous; Shizuku fork paths; Telegram folder grant no longer aborts the rest of the library scan; folder long-press menu; swipe down anywhere to close the full player. Tool rules for the free CLIs landed in the same period. Search "Recently picked" and some NUL-in-filename work slipped. Resume-from-last-position was confirmed working by the owner (t89u). GitHub Release notes correctly say GPL-3.0-or-later. |
| 0.8.3 | 2026-11-19 | Library rows: Recently played, Recently added, Most played (up to 1,000). Scroll/jank work on Search, Library, Settings, Folders. A `v0.8.3` tag exists at `41c9cdc` on a weaker build and has **no GitHub Release**; do not install from that tag. |
| 0.8.4 | 2026-11-19 (published 20 Nov 2026, 03:51 Asia/Tehran) | **Current Latest** (`e16483b`, versionCode 13), signed with the same certificate as 0.8.1–0.8.3. Recently picked in Search (played songs, not typed queries); empty subtitle instead of "Unknown artist"; fewer full rescans; baseline profile. Fixes: playing song's own cover on mini player, notification, lock screen, and widget; tapping the notification opens the full player; huge/damaged covers must not OOM; Telegram helper must not stay running after Nava is closed. Emulator jank numbers were not shown to improve and are not phone-truth; smoothness is judged on his POCO. |
| 0.8.5 | 2026-11-26 (prepared, not published) | versionName 0.8.5, versionCode 14 on `rel/0.8.5`. Backlog in §3.2 is in this cut (folder header, alphabet scroller, mini-player swipe, Recently picked, auto-advance, queue swipe, play history, folder pin swipe, Next up, debug log) plus page-by-page scan saves. Publication stays with the operator. Telegram features need the arm64-v8a or universal build. |
| 0.9.0 | 2026-11-26 (prepared, not published) | versionName 0.9.0, versionCode 15 on `rel/0.9.0`. Design system, nine styles, library hub, album rows, opaque sort sheet, artist-name parsing, search overlay, new icon. Publication stays with the operator. |

---

## 8. Known issues and user-reported bugs

Status after the 0.8.4 device-test conversation (21 November 2026) and the 23 November 2026 answers.

| Issue | Status |
|---|---|
| Full player / mini player / Home do not follow auto-advance (notification is correct) | Open — 0.8.5 #7, high priority (t108u) |
| Recently played / Most played miss plays at random | Open — 0.8.5 #9, likely same root cause (t110u) |
| Next up setting not applied | Open — 0.8.5 #11 (t112u, t85u) |
| First launch / index very slow; jank remains after index (Settings, Search, Library, Folders first tap/scroll; skip-next delay) | Open — 0.8.5 #4 (t102u, t86u, t87u, t95u) |
| Mini player swipe: missing cover and transport buttons; swipe next/prev not finished | Open — 0.8.5 #5 (t105u, t106u) |
| Blank Recently played tile `mp3_89111` | Open — check with 0.8.5 #7 |
| **Shizuku / on-device Telegram in 0.8.4 is not working correctly** (cannot reliably see official Telegram downloads; earlier: "Connected — 0 songs", Sources crash, grant killing the rest of the library) | **Open known issue**, confirmed 23 November 2026. Iterated in 0.8.1–0.8.4; still broken on his phone. High priority, but 0.8.5 work stays gated on «تموم شد». |
| Hidden Telegram sign-in (phone/QR failure was reported on 0.8.0) | Sign-in UI intentionally hidden; code commented out, not deleted. Revisit later, after other priorities. |
| Universal APK install failed on a clean install at 0.7.0 | arm64 is the recommended APK; universal is fallback. **Uncertain** if universal installs cleanly now. |
| Search history / Recently picked incomplete in 0.8.2–0.8.3 | 0.8.4 shipped Recently picked for **played** search results (remove one, clear all). Typed-query history was deprioritized (t84u): keep code commented out; do not treat typed history as the required feature. |
| Baseline profile sometimes shipped empty/seed-only | Recurring build issue; 0.8.4 claims a generated profile. First-open jank on device is still reported. |
| Favorite / like animation incorrect in some cases | Reported on 0.8.0 (t72u). Confirm it stayed fixed; if not, treat as a bug. |
| Garbled song title / metadata display in some cases | Reported on 0.8.0 (t72u); hostile-metadata work landed in 0.8.3–0.8.4. Confirm on device. |

---

## 9. Quality bar

Before a worker marks a PR ready, and before the GramMusic Android agent merges to `master`:

- Follow standing rules in `AGENTS.md` and `docs/ai/AGENT_CORE.md`.
- SPDX `GPL-3.0-or-later` on every source file; keep the grammusic-ios / @Haskeptic credit; never the GramMusic brand. Release notes must say GPL-3.0-or-later (0.8.1, 0.8.2, and 0.8.4 notes already do).
- No secrets in the diff or in logs.
- Unit tests for the change; for regressions in playback transitions, Next up, and play-count recording, tests are mandatory (0.8.5).
- **Never** edit, delete, rename, `@Ignore`, or weaken a pre-written or existing test unless the task lists that file under CHANGE. If a test seems wrong, report `TEST DISAGREEMENT`.
- Song metadata is hostile input. No title, artist, album, genre, or file name may crash or break the app (t93u).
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
- Performance work should be measured when possible (Macrobenchmark / baseline profile / timings on the owner's device). Emulator jank numbers vary and are not treated as phone-truth.
- A version is published for the owner to test only when the agreed items are implemented and tests actually pass — not when a changelog merely claims they are done. After he says «تموم شد» for 0.8.5, fix everything needed, publish once tests pass, and report, without waiting on unnecessary questions (t97u).

---

## 10. Conventions

- One feature per branch and worktree, usually under `D:\Dev\...`. Conventional Commits with a body. One PR per milestone or focused ticket.
- Merge with `gh pr merge --merge` (a merge commit). Do **not** use `--delete-branch` (that flag has removed local worktrees). After the merge, delete only the remote branch (`git push origin --delete <branch>`). No force-push without the owner's confirmation; rebased work goes to a new `-final` branch name.
- Every PR updates `CHANGELOG.md` `[Unreleased]`, and should keep `docs/PROGRESS.md` and `docs/ROADMAP.md` honest.
- Free-CLI protocol (weak models): RESTATE → LOCATE → PLAN → EDIT → VERIFY → REPORT. Small diffs; at most two fix rounds unless the dispatching agent says otherwise.
- On the maintainer PC: no dangerous or unsafe commands; no deletions of pre-existing files; no changes to system, security, Defender, firewall, registry, execution policy, or PATH; no admin elevation; no internet-piped scripts. Ask before any Windows feature change. Never list full process command lines. Never print secrets.
- The branch `feat/m4-telegram` is leftover; **do not touch it** (do not delete, rebase, or develop on it) unless the owner clearly agrees.
- Architecture module names in `docs/architecture/` win over skill path aliases. Skill map: `docs/SKILLS.md`.
- Design: dark-first, green accent unless the owner picks a new color, pinned folders first on Home, no unsolicited UI redesign.

---

## 11. How work flows now (23 November 2026)

**The GramMusic Android Grok Bot agent** (chat/agent id `a54541b8-3c79-460b-8d43-90cd39655d19`) takes feature requests and bug reports from the owner, keeps this memory accurate, and is the single owner of Nava: it reviews and merges to `master`, shows him release APKs, and dispatches tasks on demand only to free workers on the maintainer PC (OpenClaw, Hermes Agent, and the CLIs OpenCode, Kilo, Cline, Crush, Aider) on **separate branches**. Workers must never merge, publish a release, force-push, or change repository visibility. This workflow was **stated by owner to Primary Nov 23 (all Nava work tracked through GramMusic Android chat; no nightly workers)**.

**Nava: no Cursor models/cloud agents; free models via FreeLLMAPI only (confirmed by owner Nov 23, 2026).** Do **not** use Cursor, cursor-agent, Cursor models, or cloud agents for Nava, including for heavy or architecture work. Ordinary coding uses the free CLIs above with explicitly named models through FreeLLMAPI at `http://127.0.0.1:31415/v1`:

- Default: `nemotron-3-ultra-550b`
- Aider: `codestral-2508`
- Long reading: `gemini-3.1-flash-lite`
- A single hard question only: `qwen3.8-27b`
- Fallback order: `north-mini-code`, then `dots3-note-preview`, then `glm-4.7-flash`
- Never Claude, and never `auto` / `fusion` / `free-router` / `kilo-auto` routers

Workers must read this file first, then `docs/ai/AGENT_CORE.md`. They must not invent requirements that are not here or in a dispatch note, and they must not start unrequested or unusual work.

There is **no** standing nightly job (stated by owner to Primary Nov 23 (all Nava work tracked through GramMusic Android chat; no nightly workers)). If a build or Gradle job is already running, or the machine is short on RAM, a worker should skip or wait rather than fight other agents. The 0.8.5 backlog stays gated on «تموم شد».

---

## 12. Glossary

| Term | Meaning |
|---|---|
| Nava | This Android app (`io.github.sirtypeofficial.nava`). Working name until the owner confirms a final public name. |
| GramMusic / grammusic-ios | The upstream iOS app by @Haskeptic. Inspiration and algorithm source only; not the product name. |
| GramMusic Android agent | The Grok Bot agent that owns this repo (stated by owner to Primary Nov 23 (all Nava work tracked through GramMusic Android chat; no nightly workers); see §11). |
| TDLib | Official Telegram database library. The only allowed Telegram integration. |
| Shizuku | Optional companion app that grants elevated file access without root, used to read Telegram's protected downloads. Not working correctly for the owner in 0.8.4. |
| foss / gms | Product flavors: foss is Google-free; gms may include opt-in Crashlytics. |
| Next up | Setting that decides which songs follow when the user plays a track from a list, folder, album, search, or the whole library. |
| Recently picked | Songs the user chose from Search (played from results), not typed query strings. |
| FreeLLMAPI | Local OpenAI-compatible proxy on the maintainer PC (`http://127.0.0.1:31415/v1`) for free models used by the CLIs / OpenClaw / Hermes. |
| Octave | A third-party streaming UI studied as a visual reference only; not a backend for Nava. |
| `~/.nava-keys/` | Out-of-repo secrets: upload keystore, Telegram build keys, google-services.json. Never commit. |
| `feat/m4-telegram` | Obsolete git branch. Do not touch it unless the owner approves. |
| «تموم شد» | Owner phrase that ends 0.8.5 item collection and is the only green light to start that build. |

---

## 13. Gaps, settled answers, and remaining questions

### Settled on 23 November 2026 (and earlier, where noted)

1. **App name.** The final public name is not confirmed. Keep **Nava** as the working name until he decides. README may still say the name is temporary.
2. **Contacting @Haskeptic / grammusic@proton.me** about an official Android collaboration is **not needed for now**.
3. **Nava Wrapped** is still wanted, but **later, at lower priority**. Not in 0.8.5.
4. **Telegram sign-in UI.** Stays commented out and hidden. Re-showing phone/QR sign-in comes **later, after other priorities**.
5. **Shizuku / on-device Telegram in 0.8.4** is **not working correctly**. Recorded as a known issue in §8.
6. **Typed search history** vs Recently picked. He chose Recently picked (selected/played songs) as the required feature and asked to comment out typed-query history while keeping the code (t84u). **Superseded for the Search screen on 2026-11-26 (0.9.0 owner note 12):** Search shows submitted queries. Recently picked stays the Library row. Per-keystroke history still must not return.
7. **Release-notes license typo.** The 0.8.1 and 0.8.2 GitHub Release notes already say GPL-3.0-or-later, matching LICENSE and 0.8.4. No further edit is needed unless a new typo appears.
8. **0.8.3 tag.** Tag `v0.8.3` is at `41c9cdc` and has no GitHub Release. **v0.8.4 Latest** (`e16483b`, versionCode 13) is the only build people should install.
9. **Stale lines in older docs.** `PRODUCT_SPEC.fa.md` §14 still lists LRCLIB as out of scope; §15 still lists questions he already answered. This memory file is the override until those sentences are rewritten in a later docs PR. (`AGENTS.md` and `.cursor/rules/00-nava-core.mdc` were updated in the project-memory PR itself.)

### Still open or uncertain

- Whether the `universal` APK now installs cleanly on his phone.
- Whether favorite-animation and leftover metadata-display bugs from 0.8.0 are fully gone on the 0.8.4 device build.
When any of these is decided, append it to §6 and, if needed, update the stale sentence in the other doc in the same PR.

**Settled the same day in this chat (23 November 2026, 08:06 Asia/Tehran):** Nava: no Cursor models/cloud agents; free models via FreeLLMAPI only (confirmed by owner Nov 23, 2026). There is no exception for heavy or architecture work.
