# FacturaDIAN

Sistema de ventas y facturación para tiendas pequeñas: IVA 19 %, ReteIVA 15 %, escáner de código de barras y celular como lector.

> **Aviso:** es un proyecto académico. No envía ni valida facturas ante la DIAN, así que no reemplaza la facturación electrónica legal.

<img width="600" height="342" alt="pestanas" src="https://github.com/user-attachments/assets/3968ba93-0660-4324-8180-ee66d9b2dea1" />
<img width="600" height="342" alt="facturas_clientes" src="https://github.com/user-attachments/assets/64e8fccf-1544-4def-9cf5-4cbfb764a15d" />
<img width="600" height="343" alt="reportes" src="https://github.com/user-attachments/assets/01acf45d-220d-4522-ba55-d394aaf96206" />
<img width="600" height="345" alt="login" src="https://github.com/user-attachments/assets/453b9756-e200-427a-a9ce-8d3b4963b165" />

## Para usar el programa (Windows)

1. Instale [Java 17 o superior](https://adoptium.net) y [XAMPP](https://www.apachefriends.org) en `C:\xampp`.
2. Descargue `FacturaDIAN.zip` desde [Releases](https://github.com/Terminator2424/facturadian/releases/latest). No use el botón verde "Code".
3. Clic derecho en el ZIP y "Extraer todo".
4. Doble clic en `Iniciar_FacturaDIAN.bat`.
5. La primera vez se abre el Bloc de notas: escriba su clave en `ADMIN_PASSWORD`, guarde y cierre.
6. Entre con el usuario `admin` y esa clave.

La clave debe tener de 10 a 72 caracteres, con mayúscula, minúscula, número y símbolo, sin la palabra "admin".
El archivo `LEEME_PRIMERO.txt` explica el correo, el celular y qué hacer si algo falla.

## Funciones

- Facturas con estados Emitida, Pagada y Anulada, y descarga en PDF.
- Clientes, catálogo de productos y reportes por fechas.
- Lector de códigos de barras USB o Bluetooth.
- Celular como escáner mediante código QR, en la misma red Wi-Fi.
- Recuperación de contraseña por correo (enlace de un solo uso, 30 minutos).
- Sugerencia de nombre de producto con Open Food Facts (requiere internet).

## Roles

| Acción | Administrador | Cajero |
|---|---|---|
| Crear facturas | No | Sí |
| Ver, pagar, anular y descargar facturas | Sí | Sí |
| Clientes y reportes | Sí | Sí |
| Crear y modificar productos | Sí | No |

## Reglas de negocio

- IVA del 19 % sobre el subtotal.
- Si el cliente es agente retenedor, ReteIVA = 15 % del IVA. Total = subtotal + IVA - ReteIVA.
- Solo una factura Emitida se puede pagar, anular o recibir ítems.
- Los precios salen del catálogo y cada factura conserva el precio del momento de la venta.

## Para desarrolladores

Java 17, Quarkus 3.16, Hibernate ORM con Panache, MariaDB, Qute, Bootstrap 5, OpenPDF y Swagger.

Con MySQL de XAMPP encendido y `.env.example` copiado como `.env`:

    .\mvnw.cmd quarkus:dev          (solo computador, http://localhost:8080)
    .\dev-lan.ps1                   (con celular, https://localhost:8443)

Para generar el ZIP de usuario final: `.\Crear_Paquete.bat` (queda en `target\FacturaDIAN.zip`).

En modo desarrollo: `admin` / `Tienda2026*Dian` y `demo` / `Fact2026*Dian`.

Swagger UI disponible solo en modo desarrollo: /q/swagger-ui

### Arquitectura hexagonal

- `domain`: modelo y excepciones en Java puro.
- `application`: puertos y casos de uso.
- `infrastructure`: web, seguridad, persistencia, PDF, correo y catálogo externo.

## Seguridad

Contraseñas con BCrypt, protección CSRF, control por roles y bloqueo tras intentos fallidos.
Solo el administrador crea cajeros. Con el modo celular el programa es visible en la red local: usar solo en redes de confianza.

## Autor

Edison Javier Gonzalez Velosa. Proyecto integrador de Desarrollo Orientado a Servicios 2026-2, Universidad Santo Tomás, Seccional Tunja.
