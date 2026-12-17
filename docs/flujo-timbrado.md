# Flujo de timbrado (FR-2)

El flujo convierte una venta en un CFDI 4.0 timbrado contra el PAC simulado y guarda el folio. Vive en `api/src/main/java/fyi/bytesofjose/cfdi/stamp/`.

## Orden del flujo

1. **Validar RFCs** — emisor y receptor contra el formato Anexo 20 (`Rfc.parse`); formato inválido devuelve error tipado `VALIDATION`.
2. **Validar receptor** — el RFC del receptor debe existir en el catálogo (`ReceptorCatalog`); si no, `VALIDATION` y nunca se llama al PAC.
3. **Validar venta** — total mayor que cero, fecha de emisión y concepto presentes, y emisión dentro de las 72 horas previas al timbrado.
4. **Construir XML** — `CfdiXmlBuilder` genera el Comprobante 4.0 con emisor, receptor y un concepto, escapando el texto del usuario.
5. **Sellar con CSD** — `MockCsdSealer` revisa la vigencia del certificado **antes** de llamar al PAC: vencido o aún no vigente devuelve `VALIDATION`. El sello simulado es un resumen determinista, no una firma criptográfica SAT real.
6. **Timbrar** — `MockPacProvider` deriva el UUID de forma determinista del XML sellado, guarda el timbre y devuelve el mismo `Timbre` si el mismo XML se timbra otra vez (idempotente); ver `docs/pac-simulado.md` (FR-5) para las banderas de inyección de fallos (duplicado, CSD vencido, timeout).
7. **Guardar el folio** — `FolioStore` persiste UUID, RFCs, total, estado `TIMBRADO`, XML sellado y fecha; un UUID repetido devuelve `DUPLICATE` y no crea una segunda fila.

## Costuras para los siguientes issues

- FR-5 (PAC simulado) vive en `docs/pac-simulado.md`: UUIDs deterministas, timbrado idempotente y banderas de fallo sobre `MockPacProvider`.
- FR-6 (almacén Postgres) reemplaza `InMemoryFolioStore` y `InMemoryReceptorCatalog` sin tocar el flujo: misma interfaz, otra implementación.
- Un adaptador PAC real implementa `PacProvider` y un sellador real implementa `CsdSealer`; el servicio no cambia.

## Errores

Todo fallo de negocio regresa como `PacResult.Err` con `PacError.Code` tipado (`VALIDATION`, `DUPLICATE`), nunca como excepción cruda. Los mensajes visibles para el usuario van en español; el código va en inglés.
