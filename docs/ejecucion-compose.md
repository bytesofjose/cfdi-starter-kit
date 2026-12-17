# Ejecución con compose (FR-8)

Un solo comando levanta api + db + demo desde un clon limpio. Evidencia de la prueba de arranque en frío al final.

## Servicios

| Servicio | Imagen / build | Puerto host | Notas |
|---|---|---|---|
| `api` | `api/Dockerfile` (Maven 3.9 + Temurin 21, luego JRE 21 alpine) | `8080` (`API_PORT`) | Espera a que `db` esté healthy; corre la migración Flyway `V1__folios.sql` al arrancar |
| `db` | `postgres:16-alpine` | interno `5432` | Volumen `pgdata`; healthcheck `pg_isready` |
| `demo` | `demo/Dockerfile` (node 22 build + nginx alpine) | `3000` (`DEMO_PORT`) | nginx sirve la SPA y proxifica `/api/` hacia `api:8080` (mismo origen, sin CORS) |

Los puertos de host se parametriza con `API_PORT` / `DEMO_PORT` (defaults `8080` / `3000`) por si están ocupados en la máquina local.

## API HTTP

- `POST /api/stamp` — cuerpo `{"emisorRfc":"AAA010101AAA","receptorRfc":"BBB020202BBB","total":100.00,"concepto":"Venta"}`; responde `{"uuid":"...","estado":"timbrado",...}` y persiste el folio en Postgres.
- `GET /api/verify/{uuid}` — responde `{"uuid":"...","estado":"timbrado|cancelado"}`.
- `POST /api/cancel/{uuid}` — cuerpo `{"motivo":"02"}`; responde el estado ya volteado en el almacen.

Errores tipados como JSON `{"code":"VALIDATION|AUTH|DUPLICATE|TIMEOUT|NOT_FOUND","message":"..."}` con HTTP `400/401/409/504/404` respectivamente. Mensajes visibles en español.

La demo precarga emisor `AAA010101AAA` y receptor `BBB020202BBB` (el receptor semilla del catálogo en memoria); el CSD de demo es un certificado simulado (`MockCsdSealer`), nunca un CSD real.

## Variables de entorno

'origine `.env.example` (único archivo de entorno versionado; `.env` real va en `.gitignore`): `PAC_MODE`, `PAC_URL`, `PAC_API_KEY`, `PAC_API_SECRET` (cuando llegue el adaptador real), `DB_URL`, `DB_USER`, `DB_PASSWORD`. En compose, `DB_URL` apunta al servicio `db` (`jdbc:postgresql://db:5432/cfdi`).

## Prueba de arranque en frío (2026-12-17)

Ejecutada sobre una copia limpia del árbol (sin `.git`, `node_modules`, `target` ni caché de capas), siguiendo el README al pie de la letra (`cp .env.example .env`, `docker compose up --build`). Como los puertos 3000/8080 estaban ocupados en la máquina de prueba, se usaron los overrides documentados `API_PORT=18080`, `DEMO_PORT=13000`; los defaults no cambian.

- Build + up en frío: **137 s** (el primer intento destapó un defecto: el jar salía sin `Main-Class` porque faltaba declarar `spring-boot-maven-plugin`; corregido y rebuild de la capa api en **53 s** — peor caso total 190 s, muy por debajo de los 10 minutos).
- `GET :13000/` → página de la demo (`<title>CFDI Starter — Demo</title>`).
- `POST /api/stamp` (vía proxy de la demo) → `{"uuid":"c9af7777-2570-3580-a97a-22dcc0415e98","estado":"timbrado",...}`.
- `GET /api/verify/{uuid}` → `timbrado`; `POST /api/cancel/{uuid}` con motivo `02` → `cancelado`.
- Fila en Postgres: `c9af7777-...|CANCELADO|BBB020202BBB` — el UUID timbrado vía HTTP existe en `folios` (round-trip api + db).
- `GET /api/verify/{uuid válido desconocido}` → `404` con `NOT_FOUND` tipado.

Bootstrap llega empaquetado en el build de la demo (sin CDN en runtime); el stack completo no necesita red más allá de descargar imágenes y dependencias en el primer build.
