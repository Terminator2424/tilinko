package com.facturadian.application.port.in;

/** Comprobar que el envío de correo funciona (pantalla del administrador). */
public interface MailDiagnosticsUseCase {

    record MailStatus(boolean mock, String host, int port, String username, String from) {}

    MailStatus status();

    /** Envía un correo de prueba y devuelve un texto con el resultado. Lanza BusinessException con el error real si falla. */
    String sendTest(String to);
}