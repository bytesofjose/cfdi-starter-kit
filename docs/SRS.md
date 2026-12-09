# SRS — cfdi-starter-kit (proposal v0.1, 2026-12-09)

Source: `Vault/Career/projects/oss-contrib/cfdi-mx-starter/`. Target repo: `bytesofjose/cfdi-starter-kit` (public, empty, created 2026-12-09).
Refs: `README.md` (problem/solution), `FLOW.md` (timbrado flow, Vault-only), `BACKLOG.md` (out of scope, Vault-only).

## 1 Vision

Mexican SaaS devs rewire PAC stamp/verify/cancel plus folio storage on every project. This starter ships that core once: a Spring Boot PAC provider interface with DTOs, a mock PAC for dev, Postgres folio storage, and a React demo. Real PAC adapters plug in later without touching flows.

## 2 Actors

- **Dev**: embeds the starter, runs mock locally, swaps in a real PAC adapter per client.
- **Contador**: validates folios through the demo verify path and folio store.

## 3 Functional requirements

- **FR-1 PAC provider interface**: Java interface `PacProvider` with `stamp(sealedXml)`, `verify(uuid)`, `cancel(uuid, motivo)`; versioned DTOs pinned to CFDI 4.0 / Anexo 20; error taxonomy (validation, auth, duplicate, timeout).
- **FR-2 Stamp flow**: build CFDI 4.0 XML → seal with CSD → PAC validates (format, live CSD, receptor RFC, no duplicate, under 72h) → PAC returns Timbre (UUID + SAT seal) → store folio + XML.
- **FR-3 Verify flow**: folio status check against SAT verifier (PAC passthrough where needed) → return estado.
- **FR-4 Cancel flow**: cancel request with motivo (incl. `02` sustitución) through PAC to SAT → verdict persisted to folio estado.
- **FR-5 Mock PAC**: in-memory impl, deterministic UUIDs for tests, failure-injection flags (duplicate, expired CSD, timeout).
- **FR-6 Folio store**: Postgres + Flyway migration; table `folios(uuid PK, rfc_emisor, rfc_receptor, total, estado, xml_path, creado_en)`; estados: `timbrado, verificado, cancelado, error`.
- **FR-7 React demo**: form (emisor, receptor, items) → stamp via mock → show UUID + estado → verify and cancel buttons.
- **FR-8 Single-docker run**: `compose up` brings api + db + demo; README quickstart under 10 minutes.

## 4 Non-functional requirements

- **NFR-1**: backend tests ≥ 80%.
- **NFR-2**: no secrets in repo; `.env.example` only.
- **NFR-3**: gitleaks clean as CI gate.
- **NFR-4**: LICENSE MIT present.
- **NFR-5**: docs in English.

## 5 Out of scope (BACKLOG, Vault-only)

Real PAC credentials, production SAT folios, complementos (Pagos, Nómina, Carta Porte), multi-PAC failover with health, white-label theming, SAT cross-check job, SaaS layer (auth, per-folio billing, tenant isolation).

## 6 Acceptance

`mvn verify` green, `compose up` serves api + demo, demo stamps a mock invoice end-to-end and shows its UUID.

## Proposed tasks

Board issues 1:1 with FR-1..FR-8 (see plan in case STATE): interface, stamp, verify, cancel, mock, folio store, demo, compose run. NFR-1..NFR-5 ride as acceptance checkboxes on each issue, not separate issues.
