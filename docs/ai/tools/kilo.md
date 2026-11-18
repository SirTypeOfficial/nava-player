<!-- SPDX-License-Identifier: GPL-3.0-or-later -->
# Kilo notes for Nava (same engine as OpenCode)
- Loaded via `instructions` in `opencode.json` (OpenCode) or `kilo.jsonc` (Kilo), together with `docs/ai/AGENT_CORE.md`.
- Headless run used by the operator: `opencode run -m freellmapi/nemotron-3-ultra-550b --dir <worktree> "<task>"` (Kilo: `kilo run ...`).
- Use the built-in read/grep/edit tools; prefer `edit` (small replace) over `write` (whole file).
- Shell is PowerShell 5: chain with `;`. Run Gradle in the foreground and wait for it to finish.
- Load skill `weak-model-protocol` if available; section 4 of AGENT_CORE.md is the same protocol.
- If the provider returns 429/502: wait, retry once; do not switch to a router model.
