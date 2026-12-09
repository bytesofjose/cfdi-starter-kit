# cfdi-starter-kit

Spring Boot starter for Mexican CFDI invoicing — timbrado (PAC stamp) plus verify/cancel — with a React demo.

Every Mexican invoice must be stamped by an authorized SAT PAC before SAT accepts it. This starter ships that core once: a PAC provider interface with DTOs, a mock PAC for dev, Postgres folio storage, and a React demo. Real PAC adapters plug in later without touching flows.

## Quickstart (Sprint 3 target)

```bash
cp .env.example .env
docker compose up --build
```

Demo: http://localhost:3000 — fill emisor/receptor/items, stamp via mock, read UUID, verify, cancel.

## Layout

- `api/` — Spring Boot: `PacProvider` interface, stamp/verify/cancel flows, folio store (lands Sprint 1–2).
- `demo/` — React form against the mock (lands Sprint 3).
- `docs/` — SRS + PDR (source of truth for scope).
- `db/` — Flyway migrations under `api/` when it lands.

## Gates

Gitleaks clean (`git config core.hooksPath .githooks`), LICENSE MIT, no secrets in repo, backend tests ≥ 80%.

## Docs

- `docs/SRS.md` — requirements FR-1..FR-8.
- `docs/PDR.md` — proposal, decisions, roadmap.
- Vault (private, never pushed): BACKLOG + NEXT_STEPS.
