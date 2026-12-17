# cfdi-starter-kit

Starter de Spring Boot para facturación CFDI mexicana — timbrado (PAC) más verify/cancel — con demo en React.

Toda factura mexicana debe ser timbrada por un PAC autorizado antes de que SAT la acepte. Este starter entrega ese núcleo una sola vez: una interfaz de proveedor PAC con DTOs, un PAC simulado para desarrollo, almacenamiento de folios en Postgres y una demo en React. Adaptadores reales de PAC se conectan después sin tocar los flujos.

## Inicio rápido

```bash
cp .env.example .env
docker compose up --build
```

Demo: http://localhost:3000 — llena emisor/receptor/concepto/total, timbra con el simulado, lee el UUID, verifica y cancela. API directa: http://localhost:8080 (endpoints `POST /api/stamp`, `GET /api/verify/{uuid}`, `POST /api/cancel/{uuid}`).

Si los puertos 3000/8080 están ocupados en tu máquina, publica otros sin tocar el compose: `API_PORT=18080 DEMO_PORT=13000 docker compose up --build`.

Atajo de un comando: `./launch.sh` hace lo mismo por ti, sin flags ni variables: siembra `.env` si falta, valida que Docker y compose existan, elige puertos libres si los default (3000/8080) están ocupados, y levanta el stack en segundo plano esperando a que cada servicio responda; imprime un resumen con la salud de demo, api y db junto a sus URL y puertos. `--foreground` lo deja en primer plano.

Evidencia de la prueba de arranque en frío (clon limpio, build + up, stamp round-trip api+db): `docs/ejecucion-compose.md` (FR-8).

## Estructura

- `api/` — Spring Boot: interfaz `PacProvider`, API HTTP (stamp/verify/cancel), almacén de folios en Postgres (`JdbcFolioStore` + migración Flyway `V1__folios.sql`).
- `demo/` — formulario React contra el simulado, servido por nginx que proxifica `/api/` hacia la API.
- `docs/` — SRS + PDR (fuente de verdad del alcance) y `docs/flujo-timbrado.md` (FR-2), `docs/flujo-verificacion.md` (FR-3), `docs/flujo-cancelacion.md` (FR-4), `docs/pac-simulado.md` (FR-5) y `docs/ejecucion-compose.md` (FR-8) y `docs/demo.md` (FR-7).
- `db/` — migraciones Flyway bajo `api/src/main/resources/db/migration/`.

## Puertas de calidad

Gitleaks limpio (`git config core.hooksPath .githooks`), LICENSE MIT, sin secretos en el repo, tests de backend ≥ 80%.

## Documentación

- `docs/SRS.md` — requisitos FR-1..FR-8.
- `docs/PDR.md` — propuesta, decisiones, hoja de ruta.
- Vault (privado, nunca se sube): BACKLOG + NEXT_STEPS.
