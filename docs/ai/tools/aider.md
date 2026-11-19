<!-- SPDX-License-Identifier: GPL-3.0-or-later -->
# Aider conventions for Nava (CONVENTIONS file)
- Loaded read-only via `read:` in the repo `.aider.conf.yml`, together with `docs/ai/AGENT_CORE.md`.
- Operator run (kit-0.8.3 `run-pr.ps1`): `aider --model openai/codestral-2508 --edit-format whole --map-tokens 1024 --max-chat-history-tokens 4096 --timeout 180 --no-auto-lint --no-auto-commits --yes-always --read <pre-written tests> --message-file .agent-task.txt <1-2 files>`.
- Aider gets only small items: 1-2 editable files, each under ~300 lines. Bigger files go to OpenCode or Kilo (`kilo run --auto`).
- Edit ONLY the files added to the chat. If another file must change, say which and stop.
- Edit format is `whole`: reply with the COMPLETE updated file. Never abbreviate with `...` or "rest unchanged".
  (0.8.2: diff/SEARCH-REPLACE edits failed to match 5-8 times per run and two runs looped until the 60-minute timeout.)
- If the proxy answers RateLimitError, the operator script switches model; do not retry in a loop.
- Kotlin: keep the SPDX header, imports sorted as in the file, 4-space indent, no wildcard imports added.
- After editing, the operator runs the task's VERIFY command and then `.\gradlew.bat check --console=plain`.
- Pre-written tests are passed with `--read`: they are the specification; never edit them.
