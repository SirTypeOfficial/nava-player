# AGENTS.md - Nava

Nava is a GPL-3.0-or-later Android music player: official TDLib plus on-device files, one library, a Kotlin Multiplatform core, Compose, and Media3.

**Read [`docs/PROJECT_MEMORY.md`](docs/PROJECT_MEMORY.md) first** in every session (vision, requirements, decision log, known issues, current workflow). Append new dated decisions to its log. Do not duplicate that document here.

- Free-CLI agents (Cline, OpenCode, Kilo, Crush, Aider): read `docs/PROJECT_MEMORY.md` and `docs/ai/AGENT_CORE.md` first. OpenCode, Kilo, Crush, and Aider also auto-load the memory file through their project config (`instructions`, `context_paths`, or `read:`).
- Always-on rule: `.cursor/rules/00-nava-core.mdc` mirrors the standing rules below. Other rules apply by glob or description and link back here. Skills: `docs/SKILLS.md`.
- Product and defaults: `docs/HANDBOOK.md`, `docs/PLAN.md`, `docs/adr/`. Module graph: `docs/architecture/overview.md`. That graph wins when a skill says `app-android` or `shared/source-telegram`. The map is in `docs/SKILLS.md`.
- One ticket at a time from `docs/IMPLEMENTATION_GUIDE.md`. Log it in `docs/PROGRESS.md`. TDLib pin: `docs/TDLIB_VERSION.md`.
- Quality gate before merge: Standing rules, section 9. Day to day, test the narrowest `:<module>:testDebugUnitTest --tests "*Name*"`.
- Never print or commit secrets. Never publish, release, or message anyone without the owner's approval.

## Standing rules

This section is the single source of truth. `.cursor/rules/00-nava-core.mdc` is the short always-on copy. Scoped rules and skills add detail and must not contradict this section.

### 1. Agent model policy

The GramMusic Android Grok Bot agent is the single owner of this repository: it reviews and merges to `master`, shows builds to the owner, takes bug reports, and dispatches tasks to free workers (OpenClaw, Hermes, and the CLIs on FreeLLMAPI) on separate branches. Ordinary coding runs in those free CLIs with explicitly named free models. Heavy or architecture work, and final review, may use Cursor with grok-4.7 only (not fast, not Auto). Never Claude models and never `auto`, `fusion`, `free-router` or `kilo-auto` routers. The 18 November 2026 rule that Cursor is unused still applies to routine tickets; the 23 November 2026 workflow in `docs/PROJECT_MEMORY.md` qualifies it. Every CLI loads `docs/PROJECT_MEMORY.md` and `docs/ai/AGENT_CORE.md` (project map, commands, conventions, weak-model protocol, forbidden actions) through its own config: `opencode.json`, `kilo.jsonc`, `.clinerules/`, `.crush.json`, `.aider.conf.yml`. Verify through code, Gradle, and unit tests. At most two fix rounds per PR.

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

Android SDK, Gradle caches, and worktrees live on drive D (`D:\Dev\...`). Drive C has little space. PowerShell 5 uses `;`, not `&&`. Files are UTF-8 without BOM. Never delete pre-existing files, SDKs, Docker or WSL data, other projects, or old worktrees.

### 8. Git workflow

One feature per branch and worktree. Conventional Commits with a body. One PR per milestone. The maintainer's agent merges its own PRs. Merge without `gh pr merge --delete-branch` (that flag removed local worktrees). Delete only the remote branch with `git push origin --delete <branch>`. Never force-push without owner confirmation. Push rebased work under a new `-final` branch name. Do not make the repository public without the owner's approval. Signed APKs are published on GitHub Releases of this private repo when the owner should test a version (see `docs/PROJECT_MEMORY.md`). Workers must not publish a release themselves. Keep `CHANGELOG.md` `[Unreleased]`, `docs/PROGRESS.md`, and `docs/ROADMAP.md` current in every PR.

### 9. Quality gate before merge

Agent and pipeline gate per PR: `.\gradlew.bat check --console=plain` then `.\gradlew.bat :android:app:assembleGmsDebug --console=plain`. The full list below is the manual release gate.

Unit tests for all modules, lint with 0 errors (app, player, telegram), assemble foss and gms debug, and `verifyFossGoogleFree`. From the repository root:

```text
.\gradlew.bat testAndroidHostTest testDebugUnitTest :android:app:testFossDebugUnitTest :android:app:testGmsDebugUnitTest :android:app:assembleFossDebug :android:app:assembleGmsDebug :android:app:lintFossDebug :android:player:lintDebug :android:telegram:lintDebug :android:app:verifyFossGoogleFree --console=plain
```

### 10. Future iOS through Kotlin Multiplatform

Keep logic in `shared/` `commonMain`. Platform code stays behind interfaces. No Android types in shared APIs.

### 11. Design

Dark-first bold design system (ROADMAP 0.7.0) with a theme engine. RTL and Persian are first-class. English and Persian string parity.
