# Nava agent skills & rules

Researched 2026-10-27. Format: open Agent Skills standard (`SKILL.md` + YAML `name`/`description`), auto-discovered by Cursor from `.cursor/skills/**` (also `.agents/skills`, `.claude/skills`). Only each skill's name+description (~100 tokens) is always in context; the body loads when relevant and `references/` files only when opened (progressive disclosure). Rules in `.cursor/rules/*.mdc`: `alwaysApply: true` = sent every request (keep tiny), `globs`/`description` = attached only when relevant.

When a skill and `AGENTS.md` standing rules disagree, `AGENTS.md` wins. When a skill and `docs/architecture/` disagree on module layout, the architecture docs and ADRs win. Mismatches that matter:

| Skill wording | Use this instead |
|---|---|
| `app-android` | `:android:app` for the shell. `NavaPlaybackService` lives in `:android:player`. |
| `shared/ui`, `shared/feature-*` | `:shared:ui:designsystem`, `:shared:ui:navigation`, `:shared:ui:feature-*` |
| `shared/domain` | `:shared:model`, `:shared:library`, `:shared:dedup`, `:shared:player:api`, `:shared:playlists`, `:shared:metadata` |
| `shared/data` | `:shared:database`, `:shared:settings` |
| `shared/source-telegram` | `:shared:telegram:api`, `:shared:telegram:tdjson`, `:shared:telegram:mock` |
| `shared/source-local` | `:shared:local` plus `:android:local` |
| `shared/core` | `NavaDispatchers` and `NavaError` (`docs/architecture/threading.md`, `errors.md`) |
| `td_json` as the Android client | Android uses Java/JNI (`libtdjni.so`, `TdApi.java`) as in `docs/ROADMAP.md` 0.4.0 and `docs/features/telegram.md`. ADR-0002 keeps `td_json` as history and as the later iOS option. Never commit the `.so` or generated `TdApi.java`. Pin: `docs/TDLIB_VERSION.md`. |
| Credentials only via `local.properties` or debug `BuildConfig` | `AGENTS.md` section 2 and `docs/architecture/security.md`: build keys come only from `~/.nava-keys/telegram.properties` into `BuildConfig` for debug and release. The credential screen is an advanced override. |
| `D:\dev\...` or `D:\Android\Sdk` | `AGENTS.md` section 7: SDK, Gradle caches, and worktrees on `D:\Dev\...`. This PC: `D:\Dev\Android\Sdk`, `D:\Dev\.gradle`. |
| `docs/ARCHITECTURE.md` | `docs/architecture/overview.md` and the rest of that folder. There is no single `ARCHITECTURE.md`. |

## kotlin-footguns: "Verifying it" paths are SimpMusic

Do not edit files under `.cursor/skills/vendor/`. The kotlin-footguns `NOTICE.md` already says the copies are unmodified.

Every **Verifying it** section in `media-playback-footguns` and `kmp-architecture-footguns` was mined from **SimpMusic** (`com.maxrave.simpmusic`, `composeApp/`, `service/lyricsService/`, `org.simpmusic.*`). Those paths are not Nava paths. A grep copied from those sections will not match this repo.

Map them before running a command:

| SimpMusic path or name | Nava equivalent |
|---|---|
| `composeApp/` | `:android:app` and `:shared:ui:feature-*` |
| `com.maxrave.simpmusic` | `io.github.sirtypeofficial.nava` |
| `service/lyricsService/` | `:shared:metadata` (lyrics). There is no lyrics service module. |
| `org.simpmusic.lyrics` | `io.github.sirtypeofficial.nava.metadata` |
| Playback service / player classes | `:android:player` (`NavaPlaybackService`, `PlayerController`) |
| Data, Room, Koin modules | `:shared:database`, `:shared:settings`, Koin modules in `docs/architecture/di.md` |
| `~/.gradle` on the owner PC | `D:\Dev\.gradle` (`GRADLE_USER_HOME`) |

If the Nava file does not exist yet, the check is "not implemented", not a failure of the trap. Do not create a SimpMusic-shaped path to make the grep succeed.

## Included - our own skills (GPL-3.0-or-later, original text, inspired by sources listed)

| Skill | Purpose | Inspired by (license) |
|---|---|---|
| `kotlin-multiplatform-architecture` | Module map, layers, expect/actual vs DI, Koin, state holders, AGP 9 KMP plugin | mmiani/kotlin-kmp-claude-agent-skills (Apache-2.0), Kotlin/kotlin-agent-skills (Apache-2.0), kotlin-footguns (GPL-3.0) |
| `jetpack-compose-material3` | Theme engine (dynamic/dark/AMOLED/presets), tokens, RTL, a11y, previews | android/skills (Apache-2.0), chrisbanes/skills (Apache-2.0), skydashnet/material-design-3-ui-skill (MIT) |
| `media3-playback-service` | MediaLibraryService, session, notification, queue/shuffle/restore, TDLib streaming DataSource | androidx/media (Apache-2.0), android/skills media3-cast-integration (Apache-2.0), kotlin-footguns (GPL-3.0) |
| `tdlib-android-integration` | Official TDLib build/CI, client lifecycle, auth, audio search, downloads, build-time keys, inline bots, API terms | tdlib/td (BSL-1.0) docs/examples |
| `telegram-downloads-reuse` | Detect music already downloaded by Telegram apps and forks, match, link, play locally, do not download again | `AGENTS.md` section 5, `docs/specs/telegram-downloads-reuse.md` |
| `release-build` | Signed release APK/AAB from master: version bump, merge gate, `~/.nava-keys`, arm64, native lib, SHA-256, annotated tag | `docs/RELEASING.md` |
| `room-kmp-and-datastore` | Room KMP + bundled SQLite, schema, FTS, migrations, duplicate-detection storage, DataStore | Android docs, mmiani kotlin-data-kmp-data-layer (Apache-2.0) |
| `android-testing` | commonTest/Turbine/Robolectric/Roborazzi/Media3 test utils; verify UI by tests | android/skills testing-setup (Apache-2.0), skydoves/android-testing-skills (Apache-2.0), chrisbanes/skills (Apache-2.0) |
| `gradle-build-performance` | Version catalog, build-logic, config/build cache, GRADLE_USER_HOME & SDK on D: | new-silvermoon/awesome-android-agent-skills (Apache-2.0), Kotlin agp9 skill (Apache-2.0) |
| `android-performance` | Startup budgets, Baseline Profiles, Macrobenchmark, R8, big lists, WorkManager | android/skills r8-analyzer/anr (Apache-2.0), skydoves/compose-performance-skills (Apache-2.0) |
| `localization-rtl-persian` | fa/ar strings, bidi isolation, Vazirmatn, Persian digits/calendar, ZWNJ-preserving normalizer | Android i18n docs, rastikerdar/vazirmatn (OFL-1.1) |
| `github-actions-android-ci` | Minute-saving CI, TDLib build job, signing secrets, cheap CI debugging | gradle/actions docs, openai/skills gh-fix-ci (Apache-2.0) |
| `android-security-secrets` | Secrets, Keystore-wrapped TDLib key, manifest/IPC, logging, license/branding compliance | android/skills permissions & intent security (Apache-2.0), OWASP MASVS |
| `token-cost-saver` | Task slicing, read-less/print-less/write-less, verify-then-stop, chat hygiene | JuliusBrussee/caveman (Apache-2.0), bm629/agent-skills token-optimization (MIT), neeeophytee/ai-cost-cutter-skills (MIT) |

## Included - vendored upstream skills (copied unmodified, LICENSE + NOTICE kept in each folder)

| Skill | Source | License | Updated | Why |
|---|---|---|---|---|
| `edge-to-edge` | https://github.com/android/skills/tree/main/system/edge-to-edge | Apache-2.0 (Google) | 2026-08-24 | Mandatory edge-to-edge on targetSdk 35+, insets/IME fixes |
| `navigation-3` | https://github.com/android/skills/tree/main/navigation/navigation-3 | Apache-2.0 | repo 2026-10-26 | Nav3 setup incl. Koin modular recipe |
| `r8-analyzer` | https://github.com/android/skills/tree/main/performance/r8-analyzer | Apache-2.0 | repo 2026-10-26 | Keep-rule audit (TDLib JNI) |
| `jetpack-compose-performance` | https://github.com/android/skills/tree/main/jetpack-compose/jetpack-compose-performance | Apache-2.0 | 2026-10-22 | Recomposition/stability/lazy lists |
| `kotlin-tooling-agp9-migration` | https://github.com/Kotlin/kotlin-agent-skills/tree/main/skills/kotlin-tooling-agp9-migration | Apache-2.0 (JetBrains) | repo 2026-10-20 | KMP + AGP 9 plugin changes |
| `superpowers/systematic-debugging` | https://github.com/obra/superpowers/tree/main/skills/systematic-debugging | MIT | 2026-11-17 | Mandatory for every bug: reproduce, trace the root cause, then fix |
| `superpowers/test-driven-development` | https://github.com/obra/superpowers/tree/main/skills/test-driven-development | MIT | 2026-11-17 | Red/green/refactor: failing regression test before the fix |
| `superpowers/verification-before-completion` | https://github.com/obra/superpowers/tree/main/skills/verification-before-completion | MIT | 2026-11-17 | Evidence before claiming done |
| `superpowers/writing-plans` | https://github.com/obra/superpowers/tree/main/skills/writing-plans | MIT | 2026-11-17 | Short written plan before multi-file work |
| `media-playback-footguns` | https://github.com/maxrave-dev/kotlin-footguns/tree/main/skills/media-playback-footguns | GPL-3.0 | 2026-10-18 | 33 Media3 traps mined from SimpMusic (a production KMP music app) |
| `kmp-architecture-footguns` | https://github.com/maxrave-dev/kotlin-footguns/tree/main/skills/kmp-architecture-footguns | GPL-3.0 | 2026-10-18 | 25 KMP/Koin/module traps from the same app |

Official skills can also be installed/updated on the PC with Android CLI: `android skills add <id> --project=.` / `android skills update --all` (check first whether Android CLI is already installed).

## Process skills (owner rule, 2026-11-17)
For every bug: follow `.cursor/skills/vendor/superpowers/systematic-debugging/SKILL.md` (root cause first) and `test-driven-development` (failing regression test first). For features touching more than a few files: `writing-plans` first. Before saying done: `verification-before-completion`. UI critique: Impeccable (not vendored; only on request). **Nava: no Cursor models/cloud agents; free models via FreeLLMAPI only (confirmed by owner Nov 23, 2026).**

## Rules & config files
- `.cursor/rules/00-nava-core.mdc` (always on): short copy of `AGENTS.md` standing rules. **Nava: no Cursor models/cloud agents; free models via FreeLLMAPI only (confirmed by owner Nov 23, 2026).** Never `-fast`, Auto, Claude, GPT, Cursor models, or cloud/background agents.
- `10-dev-environment-windows.mdc` (on demand): D: drive layout, check-before-install, disk checks.
- `20-kotlin-android.mdc` (`**/*.kt`, `**/*.kts`): code conventions.
- `30-telegram-tdlib.mdc` (Telegram paths): TDLib rules.
- `.cursorignore`: build outputs, caches, secrets, binaries, media/fonts/images. `.cursorindexingignore`: snapshots, schemas, huge generated `TdApi.java` (grep-able, not indexed).
- `AGENTS.md`: standing rules (single source of truth) plus a short pointer for non-Cursor agents.

## Cost-saving findings (what actually moves the bill)
1. Always-on context is paid every request: keep `alwaysApply` rules tiny; put detail in skills (Cursor docs: rules = always cost, skills = cost only when invoked).
2. Progressive disclosure: SKILL.md < ~5k tokens, details in `references/` (android/skills, kotlin-footguns follow this).
3. One task per chat + `docs/PROGRESS.md` handoff instead of long chats (history is re-sent each turn).
4. Locate-then-read line ranges; never re-read; ignore build/generated files (bm629 token-optimization, ai-cost-cutter context-diet).
5. Terse output: caveman measured 8.5% fewer output tokens with no quality change in a JetBrains A/B (86 tasks); its bigger win is shrinking tool output (logs/test output) - we apply this via `--quiet` + grep/tail rules.
6. Verify-then-stop and surgical patches (caveman `verify-and-stop`, `surgical-patch`, `lean-build`) prevent costly scope creep.
7. Model routing inside Cursor is not used. Nava coding uses only the named free models in `docs/PROJECT_MEMORY.md` §11, through FreeLLMAPI, never Cursor models.

## Researched but not included

| Candidate | License | Reason not included |
|---|---|---|
| JuliusBrussee/caveman (full plugin, 115k★) | Apache-2.0 | Needs Node installer/hooks and an account for "Auto"; ideas distilled into `token-cost-saver` instead |
| neeeophytee/ai-cost-cutter-skills (route-cheap, model-bakeoff, free-model-triage) | MIT | Mostly about switching/benchmarking models; Nava already has a fixed FreeLLMAPI routing list in `docs/PROJECT_MEMORY.md` §11 |
| bm629/agent-skills token-optimization | MIT | Aimed at API/SDK prompt caching; agent-relevant parts folded into `token-cost-saver` |
| chrisbanes/skills (compose-*, kotlin-concurrency-and-flow) | Apache-2.0 | High quality; overlaps our Compose/testing skills - add `compose-state-and-effects` later if needed |
| skydoves/compose-performance-skills, android-testing-skills | Apache-2.0 | Many tiny skills (26 / 40+) would bloat the always-loaded skill list; summarized into ours |
| mmiani/kotlin-kmp-claude-agent-skills | Apache-2.0 | Good but long (11-21 KB each), review-oriented; principles folded into KMP/Room skills |
| Meet-Miyani/compose-skill | MIT | Solid (Koin/Room/Nav3), overlaps; candidate if Compose quality issues appear |
| new-silvermoon/awesome-android-agent-skills | Apache-2.0 | Last push 2026-07; overlapping generic Android skills |
| aldefy/compose-skill | No SPDX license detected | License unclear - not copied |
| android/skills media3-cast-integration, testing-setup, android-permissions/intent-security, adaptive, anr-audit-and-fix | Apache-2.0 | Install on demand via `android skills add` when the phase needs them |
| JetBrains/skills catalog | mirror (per-skill upstream licenses) | Mirror of upstream skills; used for discovery only |
| anthropics/skills | mixed per skill (some source-available, not open) | General-purpose (docs, design); nothing Android-specific |
| PatrickJS/awesome-cursorrules | CC0-1.0 | Older `.cursorrules` style, generic Kotlin rules; superseded by skills |
| VoltAgent/awesome-agent-skills | MIT (list) | Index only |
| cursor.directory | site | Rate-limited (HTTP 429) during research; rules there are generic |
| maxrave-dev/kotlin-footguns other areas (data-layer, compose-screens, state-and-background) | GPL-3.0 | Useful; add later when those areas are built, to keep the skill list short |

## Licensing notes
- Apache-2.0/MIT content is GPL-3.0-compatible; GPL-3.0 (kotlin-footguns) matches our license. Keep each vendor folder's LICENSE + NOTICE.md.
- Our own skills are original text released under GPL-3.0-or-later; "inspired-by" credits are in each SKILL.md frontmatter.
- `.cursorignore` is best-effort, not a security boundary - secrets must still never be printed or committed.
