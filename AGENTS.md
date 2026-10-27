# AGENTS.md - Nava

Nava is a GPL-3.0-or-later Android music player: official TDLib plus on-device files, one library, a Kotlin Multiplatform core, Compose, and Media3. It is not GramMusic.

- Always-on rule: `.cursor/rules/00-nava-core.mdc` only. Other rules apply by glob or description. Skills: `docs/SKILLS.md`.
- Product and defaults: `docs/HANDBOOK.md`, `docs/PLAN.md`, `docs/adr/`. Module graph: `docs/architecture/overview.md`. That graph wins when a skill says `app-android` or `shared/source-telegram`. The map is in `docs/SKILLS.md`.
- One ticket at a time from `docs/IMPLEMENTATION_GUIDE.md`. Log it in `docs/PROGRESS.md`. TDLib pin: `docs/TDLIB_VERSION.md`.
- After the wrapper exists, build `gradlew.bat :android:app:assembleFossDebug`. Test the narrowest `:<module>:testDebugUnitTest --tests "*Name*"`.
- Commits use Conventional Commits and a `Signed-off-by` trailer. One ticket, one PR. Do not push to `master`.
- Never print or commit secrets. Never publish, release, or message anyone without the owner's approval.
