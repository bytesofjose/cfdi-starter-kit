# PDR — cfdi-starter-kit (proposal v0.1, 2026-12-09)

Type: proposal, no code yet. Target: `bytesofjose/cfdi-starter-kit`, public, empty (created 2026-12-09, nothing pushed).

## Decision

Build mock-first in three slices, then publish:

1. **Skeleton** (FR-1 + FR-5 + FR-6): `PacProvider` interface + DTOs + mock PAC + Postgres folios + CI + compose shell.
2. **Flows** (FR-2 + FR-3 + FR-4): stamp / verify / cancel against the mock, tests ≥ 80%.
3. **Demo + publish** (FR-7 + FR-8): React demo, quickstart, push main, tag v0.1.0, fresh-clone proof, GH board live.

## Alternatives considered

- **Real-PAC-first**: rejected. Needs PAC credentials nobody holds yet; blocks the dev loop and pollutes the repo with secrets risk.
- **Demo-first**: rejected. UI without the provider contract hardens the wrong seams.

## Gates (publish)

Gitleaks clean, LICENSE MIT, README quickstart, `.env.example`, no secrets, `mvn verify` green, fresh-clone proof, GH Projects board from SRS use cases (8 issues, table + kanban views).

## Risks

- **SAT / Anexo 20 drift**: mitigate by pinning versioned DTOs behind `PacProvider`; adapter absorbs rule changes, flows stay stable.
- **Scope creep (complementos, multi-PAC, SaaS)**: mitigate by keeping them in Vault BACKLOG only, never in v0.1.0 issues.
- **Naming**: repo `cfdi-starter-kit` wins for code and board; Vault/case `cfdi-mx-starter` kept as alias. Confirmed by Joe 2026-12-09.

## Roadmap

- Sprint 1: skeleton proof (interface, mock, folios, CI green, compose up).
- Sprint 2: flows + tests (stamp/verify/cancel on mock, 80%).
- Sprint 3: demo + publish (push + tag v0.1.0 need explicit go per external-server rule; repo created 2026-12-09).
