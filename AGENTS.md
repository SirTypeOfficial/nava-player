# AGENTS.md - Nava

Nava is a GPL-3.0-or-later Android music player: official TDLib plus on-device files, one library, a Kotlin Multiplatform core, Compose, and Media3.

**Read [`docs/PROJECT_MEMORY.md`](docs/PROJECT_MEMORY.md) first** in every session (vision, requirements, decision log, known issues, current workflow). Append new dated decisions to its log. Do not duplicate that document here.

**Only MohammadReza's stated requests.** No agent or worker may start unrequested or unusual work, invent features, or go beyond a dispatch note and `docs/PROJECT_MEMORY.md`.

- Free-CLI agents (Cline, OpenCode, Kilo, Crush, Aider): read `docs/PROJECT_MEMORY.md` and `docs/ai/AGENT_CORE.md` first. OpenCode, Kilo, Crush, and Aider also auto-load the memory file through their project config (`instructions`, `context_paths`, or `read:`).
- Always-on rule: `.cursor/rules/00-nava-core.mdc` mirrors the standing rules below. Other rules apply by glob or description and link back here. Skills: `docs/SKILLS.md`.
- Product and defaults: `docs/HANDBOOK.md`, `docs/PLAN.md`, `docs/adr/`. Module graph: `docs/architecture/overview.md`. That graph wins when a skill says `app-android` or `shared/source-telegram`. The map is in `docs/SKILLS.md`.
- One ticket at a time from `docs/IMPLEMENTATION_GUIDE.md`. Log it in `docs/PROGRESS.md`. TDLib pin: `docs/TDLIB_VERSION.md`.
- Quality gate before merge: Standing rules, section 9. Day to day, test the narrowest `:<module>:testDebugUnitTest --tests "*Name*"`.
- Never print or commit secrets. Never publish, release, or message anyone without the owner's approval.

## Standing rules

This section is the single source of truth. `.cursor/rules/00-nava-core.mdc` is the short always-on copy. Scoped rules and skills add detail and must not contradict this section.

### 1. Agent model policy

The GramMusic Android Grok Bot agent reviews and merges to `master`, shows builds to the owner, takes bug reports, and is the single owner of this repository, dispatching tasks to free workers (OpenClaw, Hermes, and the CLIs on FreeLLMAPI) on separate branches — stated by owner to Primary Nov 23 (all Nava work tracked through GramMusic Android chat; no nightly workers). Ordinary coding runs only in those free CLIs with explicitly named free models through `http://127.0.0.1:31415/v1` (default `nemotron-3-ultra-550b`; Aider `codestral-2508`; long reading `gemini-3.1-flash-lite`; `qwen3.8-27b` only for a single hard question; fallbacks `north-mini-code`, `dots3-note-preview`, `glm-4.7-flash`). Never Claude models and never `auto`, `fusion`, `free-router` or `kilo-auto` routers. **Nava: no Cursor models/cloud agents; free models via FreeLLMAPI only (confirmed by owner Nov 23, 2026).** *(Superseded for 0.9.0 only: the owner approved Cursor with grok-4.7-xhigh for that release. See the section "0.9.0 design system". This sentence still applies to every other release.)* Do not use Cursor, the cursor-agent CLI, Cursor models, or cloud agents for Nava, including for heavy or architecture work. Details: `docs/PROJECT_MEMORY.md` §11. Every CLI loads `docs/PROJECT_MEMORY.md` and `docs/ai/AGENT_CORE.md` through its own config: `opencode.json`, `kilo.jsonc`, `.clinerules/`, `.crush.json`, `.aider.conf.yml`. Verify through code, Gradle, and unit tests. At most two fix rounds per PR.

### 2. Secrets

Never commit or print secrets: keystores, `keystore.properties`, `local.properties`, `google-services.json`, `telegram.properties`, `api_id` / `api_hash` values, TDLib `.so` files, or generated `TdApi.java`. The release signing key and all key files live only in `~/.nava-keys/` outside the repo. Every update must be signed with the same upload key. Losing it blocks updates. Telegram build keys come only from `~/.nava-keys/telegram.properties` into `BuildConfig`. The runtime credential screen is an advanced override. Never hardcode keys.

### 3. License and credit

GPL-3.0-or-later. SPDX header on every source file. Nava is inspired by grammusic-ios — credit grammusic-ios and @Haskeptic in the README and About. Never use the GramMusic name, logo, or brand.

### 4. Telegram

Official TDLib only (pinned version in `docs/TDLIB_VERSION.md`). No MTProto reimplementation. No third-party Telegram SDKs. Respect TDLib's cache.

### 5. Core product rule — reuse Telegram downloads

Music already downloaded by the official Telegram apps (and forks: Telegram Web build, Plus, Telegram X, Nekogram, and others) on the device must be detected (MediaStore, with SAF as fallback), matched to Telegram messages (file name + exact size + duration/title/performer; head hash as tie-breaker), linked in the database, and played locally. Never download that file again. Dedup must show one entry. Spec: `docs/specs/telegram-downloads-reuse.md`.

### 6. Flavors

`foss`: no Google, Firebase, Play, or ML Kit. Enforced by `verifyFossGoogleFree` and `FossManifestTest`. `gms`: Firebase Crashlytics only, with explicit opt-in consent, off by default.

### 7. Dev environment (Windows maintainer PC)

Android SDK, Gradle caches, AVD data, and worktrees live on drive D (`D:\Dev\...`). Drive C has little space. PowerShell 5 uses `;`, not `&&`. Files are UTF-8 without BOM. Never delete pre-existing files, SDKs, Docker or WSL data, other projects, or old worktrees. No dangerous or unsafe commands: no changes to system, security, Defender, firewall, registry, execution policy, or PATH; no admin elevation; no internet-piped scripts. Ask before any Windows feature change.

### 8. Git workflow

One feature per branch and worktree. Conventional Commits with a body. One PR per milestone. The maintainer's agent merges its own PRs with `gh pr merge --merge`. Do not pass `--delete-branch` (that flag removed local worktrees). Then delete only the remote branch with `git push origin --delete <branch>`. Never force-push without owner confirmation. Push rebased work under a new `-final` branch name. Do not make the repository public without the owner's approval. Signed APKs are published on GitHub Releases of this private repo when the owner should test a version (see `docs/PROJECT_MEMORY.md`). Workers must not publish a release themselves. Keep `CHANGELOG.md` `[Unreleased]`, `docs/PROGRESS.md`, and `docs/ROADMAP.md` current in every PR.

### 9. Quality gate before merge

Agent and pipeline gate per PR: `.\gradlew.bat check --console=plain` then `.\gradlew.bat :android:app:assembleGmsDebug --console=plain`. The full list below is the manual release gate.

Unit tests for all modules, lint with 0 errors (app, player, telegram), assemble foss and gms debug, and `verifyFossGoogleFree`. From the repository root:

```text
.\gradlew.bat testAndroidHostTest testDebugUnitTest :android:app:testFossDebugUnitTest :android:app:testGmsDebugUnitTest :android:app:assembleFossDebug :android:app:assembleGmsDebug :android:app:lintFossDebug :android:player:lintDebug :android:telegram:lintDebug :android:app:verifyFossGoogleFree --console=plain
```

### 10. Future iOS through Kotlin Multiplatform

Keep logic in `shared/` `commonMain`. Platform code stays behind interfaces. No Android types in shared APIs.

### 11. Design

Dark-first bold design system (ROADMAP 0.7.0) with a theme engine. RTL and Persian are first-class. English and Persian string parity. For the 0.9.0 release, the next section overrides the earlier no-redesign posture.

## 0.9.0 design system

The owner approved both of the following for the 0.9.0 release only. The older sentences in section 1 and section 11 stay in place for every other release.

- Cursor with grok-4.7-xhigh. This is the exception marked on the "no Cursor" sentence in section 1.
- A major UI/UX overhaul, including deleting dead or duplicate UI that the new screens replace. This overrides the 2026-11-18 decision to stop visual redesign, for 0.9.0 only.

Visual source of truth: [`docs/design/DESIGN_SYSTEM.md`](docs/design/DESIGN_SYSTEM.md). Scoped rule: `.cursor/rules/40-design-system.mdc` (attaches for `android/app/**/ui/**` and `shared/ui/**`).

Still required: tokens only (no hardcoded dp, sp, color, shape, or duration); one motion spec scaled by animation intensity and forced off when the system remove-animations setting is on; touch targets at least 48dp; text contrast at least 4.5:1 (3:1 for large text); RTL and Persian first-class; English and Persian string parity; hostile metadata shown only through `isolate()` / `DisplayMetadataNormalizer`; no GramMusic name, logo, or brand. Telegram is out of scope for the redesign: do not break it, keep sign-in commented out, and do not touch `feat/m4-telegram`.

[`docs/ui/design-system.md`](docs/ui/design-system.md) still describes the theme shipped through 0.8.x. Implementation tasks move the code onto `docs/design/DESIGN_SYSTEM.md`. They do not keep two default palettes.
