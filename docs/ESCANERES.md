# Escáneres y celular en FacturaDIAN

La app acepta tres formas de leer códigos de barras. Las tres entregan el código a la misma pantalla
(Nueva factura y Registrar producto), así que el resto de la lógica no cambia.

| Fuente | Cómo funciona | Requisitos |
|---|---|---|
| Lector físico (USB, 2.4G, Bluetooth) | Modo teclado: escribe el código y envía Enter | Lector en modo "HID keyboard emulation" |
| Cámara de este equipo | Librería html5-qrcode (local) | HTTPS o localhost |
| Celular vinculado con QR | El celular envía los códigos al servidor; el computador los recoge cada segundo | Misma red Wi-Fi y HTTPS (o un túnel) |

## 1. Lector físico

### Cómo lo reconoce la app

Un navegador no puede ver qué dispositivos USB hay conectados: el lector se presenta como un teclado.
`scanner.js` reconoce un escaneo por su patrón: al menos 6 caracteres con menos de 50 ms entre tecla y
tecla, terminados en Enter (o Tab) dentro de 150 ms. Una persona escribiendo no llega a esa velocidad.

Por eso el panel dice "sin actividad" hasta el primer escaneo, y después "activo". La app recuerda en ese
equipo que ya se usó un lector. Si en 12 segundos no hay actividad ni celular vinculado, el panel
sugiere usar el celular.

### Modo del lector: debe ser teclado

Hay varios modos de conexión y solo uno funciona con esta app:

- **USB HID Keyboard Emulation (teclado):** es el que sirve. Es el modo por defecto en las guías
  de Zebra revisadas.
- **USB HID POS (usage page 0x8C):** el lector no escribe en el navegador; Windows lo maneja con su
  controlador propio. No lo uses con esta app.
- **Serial / CDC / SSI / SPP (Bluetooth serie):** tampoco escribe en el navegador.
- **Bluetooth HID:** sirve, como teclado Bluetooth. En iPhone/iPad suele ocultar el teclado en pantalla
  mientras está conectado (algunos fabricantes traen un botón o código para alternarlo).

Cada fabricante cambia el modo escaneando un código de configuración de su manual.

### Parámetros del fabricante que importan

- Sufijo Enter (CR) activo: sin él no se reconoce el fin del escaneo.
- Retardo entre teclas ("keystroke delay"): dejarlo en cero o muy bajo (la app tolera hasta 50 ms).
- Anulación de Bloq Mayús ("caps lock override"): evita mayúsculas invertidas.
- Distribución de teclado: si el guion sale como apóstrofe, el lector usa teclado US y Windows está en español.
- Códigos con solo dígitos (EAN-13, EAN-8, UPC-A) evitan casi todos los problemas de caracteres.

### Prueba sin lector

Abre la consola del navegador (F12) en Registrar producto o Nueva factura y pega:

    '7701000000009'.split('').forEach((c,i)=>setTimeout(()=>document.dispatchEvent(new KeyboardEvent('keydown',{key:c,bubbles:true})),i*5));setTimeout(()=>document.dispatchEvent(new KeyboardEvent('keydown',{key:'Enter',bubbles:true})),70);

### Modelo visto en AliExpress

"Escáner de código de barras omnidireccional 1D 2D portátil" (variante U12 Wired 2D), con versiones USB,
2.4G y Bluetooth. No verificado: el modo por defecto, el sufijo Enter y la velocidad. Se comprueba con
el Bloc de notas: al escanear deben aparecer los dígitos y un salto de línea.

## 2. Celular vinculado con QR

### Cómo funciona

1. En el computador, el usuario (cajero o administrador) pulsa "Conectar celular". El servidor crea una
   vinculación con un token aleatorio de 128 bits, ligado a ese usuario.
2. El QR contiene `https://IP-DEL-PC:8443/m/<token>`.
3. El celular abre esa página (sin iniciar sesión). Solo puede enviar códigos a ese computador:
   no tiene acceso a facturas, clientes ni nada más.
4. Cada código leído se envía por POST; el servidor responde con el nombre del producto si existe.
5. El computador consulta `/escaner/sesion/<token>/lecturas` cada segundo y trata cada código igual que
   uno del lector.

Seguridad: el token vence a las 2 horas sin actividad (12 horas como máximo), se invalida con
"Desvincular", el servidor limita a 8 lecturas por segundo y valida el formato del código.
Las vinculaciones viven en memoria: para varios servidores habría que moverlas a Redis o base de datos.

### Arranque en la red local

    powershell -ExecutionPolicy Bypass -File .\dev-lan.ps1

Detecta la IP, genera un certificado autofirmado con esa IP y arranca en el puerto 8443.
Una vez, en PowerShell como administrador, permite el puerto:

    New-NetFirewallRule -DisplayName "FacturaDIAN 8443" -Direction Inbound -Protocol TCP -LocalPort 8443 -Action Allow -Profile Private

El Wi-Fi debe estar marcado como red "Privada" en Windows. La primera vez el celular mostrará un aviso
del certificado: es normal (es un certificado propio); se acepta y se continúa.

### Variables de entorno

| Variable | Para qué |
|---|---|
| `APP_LAN_IP` | IP que va en el QR (la define `dev-lan.ps1`) |
| `APP_PUBLIC_BASE_URL` | URL base completa del QR (túnel o pruebas locales) |

### Prueba local sin celular

    $env:APP_PUBLIC_BASE_URL = 'http://localhost:8080'
    .\mvnw.cmd quarkus:dev

Pulsa "Conectar celular", copia el enlace y ábrelo en una ventana nueva (mejor una ventana aparte que una
pestaña, porque las pestañas en segundo plano van más lentas). Escribe un código en el cuadro manual
y pulsa Enviar: debe aparecer en la pantalla del computador. Al terminar: `Remove-Item Env:APP_PUBLIC_BASE_URL`.

### Si el certificado propio da problemas

Opción de respaldo: un túnel con HTTPS válido, por ejemplo Cloudflare Tunnel apuntando al puerto 8443,
y `APP_PUBLIC_BASE_URL` con la URL pública. Ojo: eso expone la pantalla de login a internet.

## 3. Referencias oficiales

- Zebra, guía del DS4678 (valores por defecto USB): https://docs.zebra.com/us/en/scanners/general/ds4-series/ds4678-prg/usb-interface/usb-parameter-defaults.html
- Zebra, guía del DS82 (parámetros USB y Bluetooth HID): https://docs.zebra.com/us/en/scanners/general/ds8-series/ds82-prg/c-param-desc-usb-interface/r-ds82-usb-interface-connection/c-param-desc-usb-host-parameters.html
- Microsoft, lectores de código de barras compatibles con Windows (modo HID POS y SPP): https://learn.microsoft.com/en-us/windows/uwp/devices-sensors/pos-device-support
- Microsoft, soporte de dispositivos de punto de venta: https://support.microsoft.com/en-us/kb/923964
- USB-IF, tablas HID de punto de venta (lectores y básculas): https://usb.org/integrated-usage-table-documents
- USB-IF, especificaciones HID: https://usb.org/hid

Para otros fabricantes (Honeywell, Datalogic, etc.) busca "programming guide" o "product reference guide"
del modelo exacto y confirma el modo HID keyboard, el sufijo Enter y el retardo entre teclas.

## 4. Pendiente

- Leer con WebHID (solo Chromium) lectores que solo funcionan en modo HID POS.
- Modo lote al registrar productos: cola de códigos del celular para completar nombre y precio después.
- Escaneo también en la pantalla de detalle de factura (agregar línea).

## 5. Calidad de lectura con la cámara

Los códigos de barras no llevan corrección de errores: lo único que hay es el dígito verificador, y
con muchas lecturas por segundo algún error pasa el verificador por casualidad. Por eso el motor
(`barcode-engine.js`) no acepta una lectura sola: exige el mismo código 2 veces seguidas con el
detector nativo, o 3 con el respaldo, además de validar el dígito verificador.

- Motor nativo (BarcodeDetector): Chrome y Samsung Internet en Android. Es el más preciso.
- Respaldo (html5-qrcode, ZXing en JavaScript): iPhone, Firefox y Chrome de escritorio en Windows.
  Es menos preciso: más luz, más cerca y quieto.
- La pantalla del celular muestra qué motor está usando.
- Consejos: código horizontal, 15-20 cm, sin reflejos (el plástico brilla), linterna si hay poca luz.
- Al registrar un producto, compara el código leído con los números impresos bajo las barras.