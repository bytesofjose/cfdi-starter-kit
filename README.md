# cfdi-starter-kit

Starter de Spring Boot para facturación CFDI mexicana — timbrado (PAC) más verify/cancel — con demo en React.

Toda factura mexicana debe ser timbrada por un PAC autorizado antes de que SAT la acepte. Este starter entrega ese núcleo una sola vez: una interfaz de proveedor PAC con DTOs, un PAC simulado para desarrollo, almacenamiento de folios en Postgres y una demo en React. Adaptadores reales de PAC se conectan después sin tocar los flujos.

## Inicio rápido (objetivo Sprint 3)

```bash
cp .env.example .env
docker compose up --build
```

Demo: http://localhost:3000 — llena emisor/receptor/artículos, timbra con el simulado, lee el UUID, verifica y cancela.

## Estructura

- `api/` — Spring Boot: interfaz `PacProvider`, flujos stamp/verify/cancel, almacén de folios (llega en Sprint 1–2).
- `demo/` — formulario React contra el simulado (llega en Sprint 3).
- `docs/` — SRS + PDR (fuente de verdad del alcance) y `docs/flujo-timbrado.md` (FR-2), `docs/flujo-verificacion.md` (FR-3), `docs/flujo-cancelacion.md` (FR-4) y `docs/pac-simulado.md` (FR-5).
- `db/` — migraciones Flyway bajo `api/` cuando llegue.

## Puertas de calidad

Gitleaks limpio (`git config core.hooksPath .githooks`), LICENSE MIT, sin secretos en el repo, tests de backend ≥ 80%.

## Documentación

- `docs/SRS.md` — requisitos FR-1..FR-8.
- `docs/PDR.md` — propuesta, decisiones, hoja de ruta.
- Vault (privado, nunca se sube): BACKLOG + NEXT_STEPS.
