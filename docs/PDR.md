# PDR — cfdi-starter-kit (propuesta v0.1, 2026-12-09)

Tipo: propuesta, sin código todavía. Destino: `bytesofjose/cfdi-starter-kit`, público, vacío (creado 2026-12-09, sin nada subido).

## Decisión

Construir simulado-primero en tres rebanadas, luego publicar:

1. **Esqueleto** (FR-1 + FR-5 + FR-6): interfaz `PacProvider` + DTOs + PAC simulado + folios en Postgres + CI + caparazón de compose.
2. **Flujos** (FR-2 + FR-3 + FR-4): stamp / verify / cancel contra el simulado, tests ≥ 80%.
3. **Demo + publicación** (FR-7 + FR-8): demo React, inicio rápido, subir main, etiquetar v0.1.0, prueba de clone limpio, tablero de GH vivo.

## Alternativas consideradas

- **PAC real primero**: rechazado. Necesita credenciales de PAC que nadie tiene todavía; bloquea el ciclo de desarrollo y contamina el repo con riesgo de secretos.
- **Demo primero**: rechazado. Una UI sin el contrato del proveedor consolida las costuras equivocadas.

## Puertas (publicación)

Gitleaks limpio, LICENSE MIT, inicio rápido en README, `.env.example`, sin secretos, `mvn verify` en verde, prueba de clone limpio, tablero de GH Projects desde los casos de uso del SRS (8 issues, vistas tabla + kanban).

## Riesgos

- **Deriva SAT / Anexo 20**: se mitiga fijando DTOs versionados detrás de `PacProvider`; el adaptador absorbe los cambios de reglas, los flujos quedan estables.
- **Crecimiento de alcance (complementos, multi-PAC, SaaS)**: se mantiene solo en el BACKLOG de Vault, nunca en issues de v0.1.0.
- **Deriva de nombre**: Vault y case dicen `cfdi-mx-starter`, el repo de GH es `cfdi-starter-kit`. Decisión: el nombre del repo manda para código y tablero; el case conserva una línea de alias. Confirmado por Joe 2026-12-09.

## Hoja de ruta

- Sprint 1: prueba de esqueleto (interfaz, simulado, folios, CI verde, compose up).
- Sprint 2: flujos + tests (stamp/verify/cancel sobre el simulado, 80%).
- Sprint 3: demo + publicación (subida + etiqueta v0.1.0 requieren go explícito por la regla de servidor externo; repo creado 2026-12-09).
