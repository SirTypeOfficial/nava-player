<!-- SPDX-License-Identifier: GPL-3.0-or-later -->
# Hermes Agent — Nava project memory

Official docs: https://hermes-agent.nousresearch.com/docs/user-guide/features/context-files
and persistent memory: https://hermes-agent.nousresearch.com/docs/user-guide/features/memory

When Hermes is started in the Nava checkout, it auto-loads the repo-root `AGENTS.md` (do **not** add a root `HERMES.md` or `.hermes.md` — those would replace `AGENTS.md` because only one project-context type is loaded, and `.hermes.md` / `HERMES.md` win). `AGENTS.md` points at `docs/PROJECT_MEMORY.md`.

Hermes also reads `.cursor/rules/*.mdc`. The always-on rule `00-nava-core.mdc` likewise points at the project memory.

Optional: in `~/.hermes/memories/MEMORY.md` (or `$HERMES_HOME/memories/MEMORY.md`), add a short pointer to `docs/PROJECT_MEMORY.md` in the Nava checkout so sessions that do not start in the repo still know where the canonical memory lives. Do not paste the full document there.

Do not add a `CLAUDE.md` to this repository.
