<!-- SPDX-License-Identifier: GPL-3.0-or-later -->
# OpenClaw — Nava project memory

OpenClaw does not auto-load files from this git repository. Official workspace files live in the agent workspace (default `~/.openclaw/workspace`, or `agents.entries.<id>.workspace` in `openclaw.json`) and are documented at https://docs.openclaw.ai/agent-workspace

- `AGENTS.md` is loaded at every session start (operating instructions).
- `MEMORY.md` is curated long-term memory and is loaded only in the private main session.

To point OpenClaw at Nava memory, copy the two short files in `docs/ai/openclaw-workspace/` into that workspace (merge the pointer paragraphs into any existing `AGENTS.md` / `MEMORY.md`; do not replace a persona already in `SOUL.md` or `IDENTITY.md`).

Those copies tell OpenClaw to read `docs/PROJECT_MEMORY.md` in the Nava checkout and to append durable decisions there. Do not keep a second full copy of the project memory in the OpenClaw workspace.
