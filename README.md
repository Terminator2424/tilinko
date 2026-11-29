# Tilinko

Ventas, inventario y caja para tiendas pequeñas. Funciona en tu propio computador y en tu red local.

**[Descargar el instalador](https://github.com/Terminator2424/tilinko/releases/latest)**

> Tilinko genera comprobantes de venta. **No emite factura electrónica ante la DIAN.**

## Así funciona

### Escáner y factura
![Escáner y factura](docs/img/venta.gif)

### Cuadre de caja
![Cuadre](docs/img/cuadre.gif)

## Funciones

- **Venta rápida:** lector USB/Bluetooth o el celular como escáner.
- **Cobro:** efectivo con cambio, Nequi, tarjeta y transferencia (registra el pago, no lo verifica).
- **Comprobantes:** tirilla de 58 u 80 mm y PDF. Calcula IVA 19 % y ReteIVA.
- **Control:** cuadre de caja, reportes, clientes y catálogo de productos.
- **Equipo:** administrador y cajeros; solo el administrador anula y desactiva cajeros.
- **Respaldo:** copia automática al abrir y restauración.

## Instalación

Requisito: Windows de 64 bits. No hay que instalar Java ni bases de datos.

1. Descargue `Tilinko_Instalador.exe`.
2. Si Windows muestra una advertencia (el instalador no está firmado): *Más información* > *Ejecutar de todas formas*.
3. Abra el icono **Tilinko**. La primera vez escriba su clave en `ADMIN_PASSWORD`, guarde y cierre.
4. Entre con el usuario `admin`.

La clave debe tener de 10 a 72 caracteres, con mayúscula, minúscula, número y símbolo, sin la palabra "admin".
No cierre la ventana negra mientras esté vendiendo.

## Varias cajas y celular

Instale **solo en el PC principal**. Las otras cajas abren en el navegador la dirección que muestra la ventana negra (`https://IP:8443`).
El celular se conecta con el botón **Conectar celular**.

- Todos los equipos deben estar en la misma red privada. No use el Wi-Fi de los clientes.
- El navegador avisará que la conexión no es privada, porque el certificado lo crea su propio PC: *Avanzado* > *Continuar*.

Guías: [escáneres y celular](docs/ESCANERES.md) · [correo](docs/CORREO.md)

## Datos y copias de seguridad

| Qué | Dónde |
|---|---|
| Base de datos | `%USERPROFILE%\Tilinko\datos` |
| Copias | `Documentos\RespaldosTilinko` |
| Programa y `.env` | `%LOCALAPPDATA%\Programs\Tilinko` |

Pase las copias a una memoria USB. Para recuperar una, cierre Tilinko y abra `Restaurar.bat`.

## Contraseñas

- Cada usuario cambia la suya en **Mi clave**.
- Correo de recuperación para cajeros (opcional): `MAIL_USERNAME` y `MAIL_PASSWORD` en `.env`.
- Si el administrador la olvida: en `.env` ponga la nueva en `ADMIN_PASSWORD`, agregue `ADMIN_RESET=true`, abra el programa y después borre esa línea.

## Desarrollo

Java 17, Quarkus 3.16, Hibernate ORM con Panache, H2, Qute, Bootstrap 5 y OpenPDF.

Arquitectura hexagonal: `domain` (modelo), `application` (puertos y casos de uso) e `infrastructure` (web, persistencia, PDF y correo).

Con JDK 17 y `.env.example` copiado como `.env`:

    .\mvnw.cmd quarkus:dev     (solo este PC, http://localhost:8080)
    .\dev-lan.ps1              (con celular, https://localhost:8443)
    .\Crear_Paquete.bat        (genera la carpeta de distribución)

El instalador se compila con Inno Setup usando `instalador.iss`.

## Seguridad

Contraseñas con BCrypt, protección CSRF, control por roles y bloqueo tras intentos fallidos.
La base de datos y las copias **no están cifradas**: proteja el PC con contraseña.

## Contribuir y licencia

[CONTRIBUTING.md](CONTRIBUTING.md) · Licencia [MIT](LICENSE). Las librerías incluidas conservan sus propias licencias.

## Autor

Edison Javier Gonzalez Velosa