# Tilinko

Ventas, inventario y caja para tiendas pequeñas en Windows.

> No emite factura electrónica ante la DIAN: genera comprobantes de venta.

## Instalar
1. Descargue `Tilinko_Instalador.exe` desde [Releases](https://github.com/Terminator2424/tilinko/releases/latest).
2. Instálelo y abra el icono Tilinko.
3. La primera vez escriba su clave en `ADMIN_PASSWORD`, guarde y cierre.
4. Entre con el usuario `admin`.

No necesita instalar Java ni bases de datos.

## Funciones
- Ventas con lector USB/Bluetooth o el celular como escáner.
- Efectivo con cambio, Nequi, tarjeta y transferencia (registro del pago, sin verificación automática).
- Tirilla de 58 u 80 mm y PDF.
- Cuadre de caja, reportes, clientes y productos.
- Roles de administrador y cajero; solo el administrador anula.
- Copias de seguridad automáticas y restauración.

## Varias cajas
Instale solo en el PC principal. Los demás entran desde el navegador a la dirección que muestra la ventana (`https://IP:8443`), en una red privada.

## Desarrollo
Java 17, Quarkus, Hibernate Panache, H2, Qute y OpenPDF, con arquitectura hexagonal.

    .\mvnw.cmd quarkus:dev
    .\dev-lan.ps1
    .\Crear_Paquete.bat

El instalador se genera con Inno Setup a partir de `instalador.iss`.

## Contribuir y licencia
Vea [CONTRIBUTING.md](CONTRIBUTING.md) y [LICENSE](LICENSE).

## Autor
Edison Javier Gonzalez Velosa