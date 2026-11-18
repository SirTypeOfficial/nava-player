<!-- SPDX-License-Identifier: GPL-3.0-or-later -->
# Crush notes for Nava
- Loaded via `options.context_paths` in `.crush.json`, together with `docs/ai/AGENT_CORE.md`.
- Headless run used by the operator: `crush run --quiet "<task>"` from the worktree root (model set in `~/.config/crush/crushrc`).
- Prefer the `edit` tool with a unique old string over rewriting files. Shell is PowerShell 5 (`;`, not `&&`).
- Follow AGENT_CORE.md section 4 (weak-model protocol) exactly and finish with the REPORT block.
