# ADR-0011: Independent GPL project under the temporary name

- Status: Proposed
- Date: 2026-10-27
- Deciders: default for PLAN section 13 question 1 and section 7.3 option C

## Context

GramMusic's author may ship an official Android app. PLAN offers three paths: collaborate and use their brand, fork independently, or do the neutral Phase 0/1 work under a temporary name while a human conversation happens.

An agent must not email or message the upstream author, the channel, or anyone else. Collaboration is a human decision. The engineering work cannot wait on it, and the code is GPL either way.

## Decision

- Proceed as an **independent GPL-3.0-or-later project** under the temporary name in ADR-0007.
- Do not use upstream branding (ADR-0007, handbook section 8).
- Agents do not contact upstream, do not open issues on that repository, and do not imply endorsement.
- The product owner may still choose collaboration later. Shared Kotlin under GPL can be offered by the owner. No architecture choice in these docs assumes a merge into the upstream repo.
- Phase 0 and Phase 1 go ahead. They are useful in both the independent path and a later collaboration.

## Options considered

1. **Independent work now, owner may still talk to upstream (chosen).** Matches option C without an agent sending the message.
2. **Block all work until the owner talks to upstream.** Delays the skeleton for a conversation that might not happen.
3. **Present this repo as the official Android GramMusic.** Rejected. Trademark and the owner's own note forbid it.

## Consequences

- README credit is required and prominent.
- If the owner later gets permission to use the GramMusic name, that is a new ADR that changes ADR-0007. It does not rewrite history.

## Confirmation

The product owner confirms or rejects this ADR. Silence means implement it. Rejection means "stop and wait", not "use their brand anyway".
