# SRS — cfdi-starter-kit (propuesta v0.1, 2026-12-09)

Fuente: `Vault/Career/projects/oss-contrib/cfdi-mx-starter/`. Repo destino: `bytesofjose/cfdi-starter-kit` (público, vacío, creado 2026-12-09).
Refs: `README.md` (problema/solución), `FLOW.md` (flujo de timbrado, solo Vault), `BACKLOG.md` (fuera de alcance, solo Vault).

## 1 Visión

Los desarrolladores de SaaS en México reconectan stamp/verify/cancel del PAC más el almacenamiento de folios en cada proyecto. Este starter entrega ese núcleo una sola vez: una interfaz de proveedor PAC en Spring Boot con DTOs, un PAC simulado para desarrollo, almacenamiento de folios en Postgres y una demo en React. Adaptadores reales de PAC se conectan después sin tocar los flujos.

## 2 Actores

- **Dev**: integra el starter, corre el simulado localmente, cambia a un adaptador PAC real por cliente.
- **Contador**: valida folios mediante la ruta verify de la demo y el almacén de folios.

## 3 Requisitos funcionales

- **FR-1 Interfaz de proveedor PAC**: interfaz Java `PacProvider` con `stamp(sealedXml)`, `verify(uuid)`, `cancel(uuid, motivo)`; DTOs versionados fijados a CFDI 4.0 / Anexo 20; taxonomía de errores (validación, auth, duplicado, timeout).
- **FR-2 Flujo de timbrado**: construir XML CFDI 4.0 → sellar con CSD → el PAC valida (formato, CSD vigente, RFC del receptor, sin duplicado, bajo 72h) → el PAC devuelve Timbre (UUID + sello SAT) → guardar folio + XML.
- **FR-3 Flujo de verify**: consulta de estado del folio contra el verificador SAT (passthrough del PAC donde haga falta) → devuelve estado.
- **FR-4 Flujo de cancel**: solicitud de cancelación con motivo (incl. `02` sustitución) vía el PAC hasta SAT → veredicto persistido en el estado del folio.
- **FR-5 PAC simulado**: implementación en memoria, UUIDs deterministas para tests, banderas de inyección de fallos (duplicado, CSD vencido, timeout).
- **FR-6 Almacén de folios**: Postgres + migración Flyway; tabla `folios(uuid PK, rfc_emisor, rfc_receptor, total, estado, xml_path, creado_en)`; estados: `timbrado, verificado, cancelado, error`.
- **FR-7 Demo React**: formulario (emisor, receptor, artículos) → stamp vía simulado → muestra UUID + estado → botones de verify y cancel.
- **FR-8 Ejecución docker única**: `compose up` levanta api + db + demo; inicio rápido en README bajo 10 minutos.

## 4 Requisitos no funcionales

- **NFR-1**: tests de backend ≥ 80%.
- **NFR-2**: sin secretos en el repo; solo `.env.example`.
- **NFR-3**: gitleaks limpio como puerta de CI.
- **NFR-4**: LICENSE MIT presente.
- **NFR-5**: docs en español; código fuente en inglés.

## 5 Fuera de alcance (BACKLOG, solo Vault)

Credenciales PAC reales, folios SAT de producción, complementos (Pagos, Nómina, Carta Porte), failover multi-PAC con health, theming white-label, job de cross-check SAT, capa SaaS (auth, billing por folio, aislamiento de tenants).

## 6 Aceptación

`mvn verify` en verde, `compose up` sirve api + demo, la demo timbra una factura simulada end-to-end y muestra su UUID.

## Tareas propuestas

El tablero mapea 1:1 con FR-1..FR-8 (ver plan en el case STATE): interfaz, stamp, verify, cancel, simulado, almacén de folios, demo, ejecución compose. NFR-1..NFR-5 viajan como checkboxes de aceptación en cada issue, no como issues separados.
