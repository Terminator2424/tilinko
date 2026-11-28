package com.facturadian.application.port.out;

import java.util.Optional;

public interface EmailSenderPort {

    record Message(String to, String subject, String text, String html) {}

    record Status(boolean mock, String host, int port, String username, String from) {}

    /** Envía el mensaje y bloquea hasta que el servidor SMTP lo acepta. Lanza una excepción si falla. */
    void send(Message message);

    Status status();
}