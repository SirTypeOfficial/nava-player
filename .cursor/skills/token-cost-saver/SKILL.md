---
name: token-cost-saver
description: Always-on cost discipline for AI agents working on Nava - minimal context, targeted search before reading, no re-reading, small task slices from docs/IMPLEMENTATION_GUIDE.md, plan-then-act, concise output, reuse summaries, cheap verification, and explicit stop conditions. Use on every task, and whenever context grows, a task feels large, or the owner mentions cost, tokens, speed or "be brief".
metadata:
  author: Nava contributors
  license: GPL-3.0-or-later
  inspired-by: JuliusBrussee/caveman caveman, lean-build, surgical-patch, verify-and-stop, investigate-first (Apache-2.0); bm629/agent-skills token-optimization (MIT); neeeophytee/ai-cost-cutter-skills context-diet, reasoning-effort-throttle (MIT); Cursor docs on rules vs skills
---

# Token cost saver

Target metric: tokens per COMPLETED task, not per message. A correct one-shot beats a cheap loop of 30 turns.

## 0. Model (owner's standing rule)
**Nava: no Cursor models/cloud agents; free models via FreeLLMAPI only (confirmed by owner Nov 23, 2026).** Do not use Cursor, cursor-agent, Cursor models, or cloud agents. Never `-fast`, Auto, Claude, GPT, or auto routers. Never switch to a Cursor model to save money; save by doing less, reading less, and writing less. The same error gets at most about three fix loops, then change approach. Full text: `AGENTS.md` standing rules and `docs/PROJECT_MEMORY.md` §11.

## 1. Slice before you start
- Take exactly ONE task from `docs/IMPLEMENTATION_GUIDE.md` (or the owner's message). If it touches > ~5 files or > ~400 changed lines, split it and do the first slice only.
- Write a 3-6 line plan (files, acceptance check, non-goals) before editing. No plan essays.
- One task = one chat. Start a NEW chat for the next task (long chats re-send history every turn). Carry state through `docs/PROGRESS.md` (≤ 15 lines per task: done, files, next step, open issues), not through chat history.

## 2. Read less
- Locate first: `rg -n "symbol" shared/ app-android/` or Cursor semantic search; then read only the needed line range (offset/limit), not whole files.
- Never re-read a file already read in this chat unless it changed. Keep a mental list.
- Do not open: build outputs, `.gradle/`, generated code, lockfiles, binaries, `schemas/*.json`, snapshot PNGs, vendor references not relevant to the task (.cursorignore blocks most).
- Load a skill's `references/` file only when its topic matches the code being written.
- Prefer `docs/ARCHITECTURE.md` / module README summaries over walking the tree.

## 3. Run less, print less
- Narrowest Gradle task (`:module:testDebugUnitTest --tests "*X*"`). On the Windows maintainer PC run one command: `.\gradlew.bat <tasks> --console=plain` (no `$env:` prefix, no `&&`, no pipe). Read `build/test-results` XML when the log is long.
- CI logs: `gh run view --log-failed | tail -n 80`.
- Batch independent tool calls in one step.

## 4. Write less
- Edit with minimal diffs; never rewrite a whole file to change a few lines.
- Reuse existing helpers/patterns; stdlib/platform before new dependency; no speculative abstractions, flags or "for later" scaffolding.
- Answers: result first, then at most 5 bullets. No recap of what the owner said, no tool tours, no apologies. Code/paths/commands/error strings exact.
- Exception: safety warnings, irreversible steps and owner-facing decisions are written clearly in full sentences.

## 5. Verify cheaply, then STOP
- Acceptance = the task's check passes (focused tests, compile of touched modules). Then stop: no polish, renames, extra refactors or "while I'm here" changes.
- If the same build error repeats three times, change approach. Do not run a fourth identical attempt.
- If blocked (missing secret, failing env, ambiguous requirement): stop and report the exact blocker in ≤ 5 lines instead of exploring.
- Bugs: reproduce/locate → fix at the owning layer → regression test → stop.

## 6. Never spend tokens on
- Subagents for exploration, browsing, computer-use or "visual" UI checks (forbidden in this project).
- Opening a browser to view UI; use Roborazzi/Compose tests.
- Re-generating large docs that already exist; append deltas.

## 7. Keep always-on context small
`.cursor/rules/*` with `alwaysApply: true` must stay under ~800 tokens total; put details in skills (loaded only on demand). Write rules/skills in English (Persian text usually costs noticeably more tokens than the same English).
