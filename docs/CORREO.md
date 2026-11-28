# Correo y recuperación de contraseña

## Flujo

1. En el login, "¿Olvidaste tu contraseña?" lleva a /olvide. El cajero escribe su correo.
2. La app responde siempre lo mismo, exista o no el correo.
3. Si el correo es de un cajero, llega un enlace /restablecer?token=... que vale 30 minutos y se usa una vez.
4. El cajero crea la clave nueva (misma política: 10 a 72 caracteres, mayúscula, minúscula, número y símbolo).
5. La cuenta queda desbloqueada y el login funciona con usuario o con correo.

El administrador no usa este flujo: su clave sale de ADMIN_PASSWORD en el .env.

## Seguridad

- El token es aleatorio (256 bits) y solo se guarda su hash SHA-256: la base de datos no sirve para armar enlaces.
- Vence a los 30 minutos, es de un solo uso y pedir otro invalida el anterior.
- Límite: 3 solicitudes por hora por correo y 10 por hora por IP.
- El enlace se arma con APP_PUBLIC_BASE_URL (o la IP de red local en dev-lan.ps1 o http://localhost:8080),
  nunca con el encabezado Host de la petición.
- Se envía un aviso al correo cuando la clave cambia.

## Configuración con Gmail

1. Cuenta de Google con verificación en dos pasos y una "contraseña de aplicación" (16 letras, sin espacios).
2. En el archivo .env (que no se sube a git):

       MAIL_USERNAME=tucorreo@gmail.com
       MAIL_PASSWORD=contraseña_de_aplicación

3. Reiniciar la app. Gmail tiene límites diarios de envío: sirve para pruebas y una tienda pequeña.
   Para volumen real conviene un proveedor de correo transaccional (solo cambian host, puerto y credenciales).

Otras variables: MAIL_FROM, MAIL_HOST (smtp.gmail.com), MAIL_PORT (587), MAIL_MOCK (true imprime en consola).

## Cómo comprobar que el correo sale

Entrar como administrador, menú "Correo", escribir un correo y pulsar "Enviar correo de prueba".
La pantalla muestra el modo (simulado o SMTP real) y, si falla, el error real del servidor.
Que el servidor SMTP acepte el mensaje no garantiza la entrega: revisar también la carpeta de spam.

## Errores frecuentes

- "535 ... Username and Password not accepted": se usó la contraseña normal en vez de la de aplicación,
  tiene espacios, o falta la verificación en dos pasos.
- Sin MAIL_USERNAME: el servidor rechaza el envío por falta de autenticación.
- Timeout o "connection refused": el puerto 587 está bloqueado por un firewall, antivirus o la red.
- Llega pero cae en spam: normal con cuentas nuevas; marcar como "no es spam".
- Con MAIL_MOCK=true no se envía nada: el correo aparece en la consola del servidor.

## Pendiente

- Unificar la lógica de la dirección pública (PublicUrlProvider) con la del código QR del escáner.
- Plantillas de correo con el mismo estilo de la app.