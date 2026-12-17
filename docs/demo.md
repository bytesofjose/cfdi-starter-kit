# Demo (FR-7)

Formulario para timbrar, verificar y cancelar contra el PAC simulado, sin tocar código. Levántala con el arranque rápido del README (`docker compose up --build`, demo en http://localhost:3000).

## Uso

1. Confirma RFC emisor y receptor (precargados `AAA010101AAA` y `BBB020202BBB`; el receptor es la semilla del catálogo en memoria de la API).
2. Agrega los conceptos: descripción, cantidad y precio por renglón. El total se calcula solo (suma de cantidad × precio, redondeo a 2 decimales) y se muestra bajo el botón de agregar. `Quitar` elimina un renglón; `Agregar concepto` añade otro.
3. `Timbrar` envía `POST /api/stamp` vía el proxy nginx de la demo. La tarjeta inferior muestra el **UUID** y el **estado** devueltos.
4. `Verificar` refresca el estado (`GET /api/verify/{uuid}`); si ya se canceló, lo refleja.
5. `Cancelar` pide motivo (select `01/02/03/04/99`) y voltea el estado a `cancelado` (`POST /api/cancel/{uuid}`).

Los botones se deshabilitan mientras hay una petición en curso. Si el formulario no tiene conceptos con precio, el timbrado se bloquea con un mensaje en pantalla y no sale la petición.

## Alcance y nota de modelo

`items` es alcance de presentación (FR-7): el folio persiste `concepto` y `total` únicamente. El texto guardado en `concepto` es la descripción de los renglones con su cantidad (`Tornillo x2, Tuerca x1`), y `total` es la suma calculada en el cliente. No hay filas de conceptos en la base ni persistencia del detalle renglón por renglón; eso corresponde al modelo completo de FR-2/FR-6 cuando se implemente.

Fuera de alcance (FR-7): autenticación, temas/internacionalización, y conmutador de PAC real (el timbrado siempre va al simulado).
