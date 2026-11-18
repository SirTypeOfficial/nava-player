<!-- SPDX-License-Identifier: GPL-3.0-or-later -->
# Aider conventions for Nava (CONVENTIONS file)
- Loaded read-only via `read:` in the repo `.aider.conf.yml`, together with `docs/ai/AGENT_CORE.md`.
- Operator run: `aider --yes-always --no-auto-commits --message "<task>" <file1> <file2> <file3>` (max 3 editable files).
- Edit ONLY the files added to the chat. If another file must change, say which and stop.
- Use SEARCH/REPLACE blocks that match the file exactly (copy the old lines verbatim, keep indentation).
- Kotlin: keep the SPDX header, imports sorted as in the file, 4-space indent, no wildcard imports added.
- After editing, the operator runs `.\gradlew.bat check --console=plain`; write the expected test command in your reply.
