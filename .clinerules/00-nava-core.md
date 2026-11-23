<!-- SPDX-License-Identifier: GPL-3.0-or-later -->
# Nava rules for Cline (always on)

FIRST ACTION of every task: read `docs/PROJECT_MEMORY.md` then `docs/ai/AGENT_CORE.md` with read_file and follow them. It is the shared rule file
(project map, Windows build/test commands, Kotlin/Compose/Room/Media3/Koin conventions, weak-model protocol, forbidden actions).

Non-negotiable summary (full text in AGENT_CORE.md):
1. Protocol steps: RESTATE -> LOCATE -> PLAN -> EDIT -> VERIFY -> REPORT. Restate the task, list READ/CHANGE files (CHANGE <= 3), plan <= 5 bullets, smallest diff.
2. Verify with `.\gradlew.bat check --console=plain` then `.\gradlew.bat :android:app:assembleGmsDebug --console=plain`; paste real output. Never claim done without proof.
3. No secrets (keystores, local.properties, google-services.json, API keys) printed or committed.
4. No deletions outside your diff, no push/merge/release, no force-push, never touch `feat/m4-telegram`.
5. No UI redesign. Keep SPDX GPL headers and the grammusic-ios / @Haskeptic credit. No GramMusic brand.
6. No DB/IO on the main thread; English + Persian strings together.
Shell is PowerShell 5: use `;` not `&&`. Headless operator run: `cline -P openai-compatible -m <model> --cwd <worktree> "<task>"`.
