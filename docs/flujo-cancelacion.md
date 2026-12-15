# Flujo de cancelación (FR-4)

El flujo solicita la cancelación de un folio con motivo a través del PAC: el PAC lleva la solicitud ante el SAT y el veredicto se persiste en el estado del folio. Vive en `api/src/main/java/fyi/bytesofjose/cfdi/cancel/`.

## Orden del flujo

1. **Parsear el UUID y el motivo** — `CfdiUuid.parse` y `CancelMotivo.parse` validan los formatos Anexo 20; un valor mal formado devuelve error tipado `VALIDATION`, nunca una excepción cruda.
2. **Buscar el folio** — el servicio consulta el almacén de folios por UUID; si no existe devuelve `NOT_FOUND` sin llamar al PAC, y si el folio ya está `CANCELADO` lo devuelve tal cual: cancelar dos veces tiene éxito idempotente y no crea una fila duplicada.
3. **Solicitar la cancelación** — `PacProvider.cancel(uuid, motivo)` lleva la solicitud con motivo (incluido `02`, sustitución) al PAC.
4. **Persistir el veredicto** — si el SAT acepta, el folio queda `CANCELADO` con el motivo guardado; si rechaza, el folio permanece `TIMBRADO` y el motivo del rechazo queda guardado.

## Cambios para los siguientes issues

- La sustitución no encadena folios: la factura de reemplazo se timbra como un flujo FR-2 aparte.
- Un adaptador PAC real implementa `PacProvider.cancel`; el servicio no cambia.
- La demo (FR-7) expone la cancelación como botón sobre el folio mostrado tras timbrar.

## Errores

Todo fallo de negocio regresa como `PacResult.Err` con `PacError.Code` tipado (`VALIDATION`, `NOT_FOUND`), nunca como excepción cruda. Los mensajes visibles para el usuario van en español; el código va en inglés.
