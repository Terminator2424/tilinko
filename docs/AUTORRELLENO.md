# Autorrelleno por código de barras

Un código de barras es solo un número (GTIN). No trae nombre ni precio: hay que buscarlo en una base.

## Orden de búsqueda

1. Catálogo propio (sin internet). Reconoce códigos equivalentes: un UPC-A de 12 dígitos es el mismo
   producto que un EAN-13 con un cero delante (y lo mismo para EAN-8 y GTIN-14).
2. Solo si el código es nuevo y quien registra es el administrador: Open Food Facts, que sugiere nombre,
   marca, cantidad y categoría. El precio lo escribe siempre el administrador.
3. Si no hay internet o el producto no aparece: se llena a mano.

En la base de datos queda solo lo que el administrador confirma al pulsar "Registrar y seguir".

## Configuración (variables de entorno o archivo .env)

| Variable | Valor por defecto | Para qué |
|---|---|---|
| `APP_LOOKUP_ENABLED` | `true` | `false` apaga la consulta externa |
| `APP_LOOKUP_CONTACT` | `sin-contacto` | Tu correo. Open Food Facts pide identificar la app en el User-Agent |
| `APP_LOOKUP_TIMEOUT_MS` | `3000` | Tiempo máximo de espera de la consulta |

Si la consulta falla, se pausa 60 segundos para no hacer esperar al usuario.

## Límites

- Open Food Facts es una base colaborativa de alimentos y productos empacados. Ferretería, papelería y
  productos locales casi siempre no aparecen: esos se registran a mano. No se ha medido la cobertura de
  marcas colombianas.
- La categoría sugerida es una pista automática; se puede cambiar en el formulario.
- Datos de Open Food Facts con licencia ODbL (https://opendatacommons.org/licenses/odbl/1-0/). Hay que
  dar crédito a Open Food Facts. Documentación de la API: https://openfoodfacts.github.io/openfoodfacts-server/api
- La consulta externa envía el código escaneado a un servicio de terceros. No se envía nada más.