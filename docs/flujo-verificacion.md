# Flujo de verificación (FR-3)

El flujo consulta el estado de un folio contra el verificador SAT a través del PAC: el SAT es la autoridad y el PAC lleva la consulta. Vive en `api/src/main/java/fyi/bytesofjose/cfdi/verify/`.

## Orden del flujo

1. **Parsear el UUID** — `CfdiUuid.parse` valida el formato Anexo 20; un UUID mal formado devuelve error tipado `VALIDATION`, nunca una excepción cruda.
2. **Consultar el estado** — `PacProvider.verify(uuid)` pregunta al PAC (en producción, el camino al verificador SAT); el servicio no toca el almacén de folios, así un contador puede verificar folios recibidos de proveedores que no existen localmente.
3. **Devolver el estado** — `TIMBRADO` para un folio timbrado y `CANCELADO` para uno cancelado; un UUID desconocido devuelve `NOT_FOUND` sin crash.

## Cambios para los siguientes issues

- FR-4 (cancelación) persiste su propio veredicto en el estado del folio; este flujo solo lee.
- Un adaptador PAC real implementa `PacProvider.verify`; el servicio no cambia.
- La demo (FR-7) expone la consulta como botón de verify sobre el UUID mostrado tras timbrar.

## Errores

Todo fallo de negocio regresa como `PacResult.Err` con `PacError.Code` tipado (`VALIDATION`, `NOT_FOUND`), nunca como excepción cruda. Los mensajes visibles para el usuario van en español; el código va en inglés.
