# PAC simulado (FR-5)

`MockPacProvider` es la implementación en memoria de `PacProvider` para desarrollo y pruebas sin credenciales reales ni red. Vive en `api/src/main/java/fyi/bytesofjose/cfdi/pac/`.

## Comportamiento por defecto

- **UUID determinista** — se deriva del XML sellado (`UUID.nameUUIDFromBytes`): el mismo XML produce el mismo UUID en cualquier instancia o corrida, sin importar la hora.
- **Timbrado idempotente** — timbrar dos veces el mismo XML en la misma instancia devuelve el mismo `Timbre` guardado. La protección contra duplicados sigue viva en el flujo completo: `FolioStore.save` rechaza un UUID repetido con `DUPLICATE`, así que el servicio nunca guarda dos folios iguales.
- `verify` y `cancel` se comportan como siempre: UUID desconocido devuelve `NOT_FOUND`, motivo `99` devuelve veredicto de rechazo, cualquier otro motivo aceptado marca `CANCELADO`.

## Banderas de inyección de fallos

`MockPacConfig` agrupa las banderas; `MockPacProvider` recibe la configuración por constructor y el constructor sin argumentos usa `MockPacConfig.defaults()` (sin fallos, latencia simulada de 100 ms), así que el código existente no cambia.

| Bandera | Efecto en `stamp` |
|---|---|
| `duplicateFailure` | Devuelve error tipado `DUPLICATE` ("el CFDI ya fue timbrado") |
| `expiredCsdFailure` | Devuelve error tipado `VALIDATION` ("el certificado CSD está vencido") |
| `timeoutFailure` | Espera `simulatedLatency` y devuelve error tipado `TIMEOUT` ("el PAC no respondió a tiempo") |

Las banderas solo afectan a `stamp`; `verify` y `cancel` no cambian. La latencia simulada es un `Duration` de configuración: el llamador decide cuánto tarda el "timeout" simulado.

Nota sobre el CSD vencido: la revisión real de vigencia vive en `MockCsdSealer` y ocurre antes de llamar al PAC; esta bandera permite simular el mismo error a nivel PAC cuando se quiere probar ese camino sin pasar por el sellador.

## Ejemplo

```java
MockPacConfig config = new MockPacConfig(true, false, false, Duration.ofMillis(100));
MockPacProvider pac = new MockPacProvider(config);
```

## Errores

Todo fallo regresa como `PacResult.Err` con `PacError.Code` tipado (`VALIDATION`, `DUPLICATE`, `TIMEOUT`), nunca como excepción cruda. Los mensajes visibles para el usuario van en español; el código va en inglés.
