package com.facturadian.infrastructure.adapter.out.mail;

import com.facturadian.application.port.out.EmailSenderPort;
import io.quarkus.mailer.Mail;
import io.quarkus.mailer.Mailer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** Envía correos con la extensión mailer de Quarkus (SMTP o modo simulado por consola). */
@ApplicationScoped
public class MailerEmailSenderAdapter implements EmailSenderPort {

    @Inject
    Mailer mailer;

    @ConfigProperty(name = "quarkus.mailer.mock", defaultValue = "false")
    boolean mock;

    @ConfigProperty(name = "quarkus.mailer.host", defaultValue = "localhost")
    String host;

    @ConfigProperty(name = "quarkus.mailer.port", defaultValue = "25")
    int port;

    @ConfigProperty(name = "quarkus.mailer.username")
    Optional<String> username;

    @ConfigProperty(name = "quarkus.mailer.from")
    Optional<String> from;

    @Override
    public void send(Message message) {
        Mail mail = Mail.withHtml(message.to(), message.subject(), message.html());
        mail.setText(message.text());
        mailer.send(mail);
    }

    @Override
    public Status status() {
        return new Status(mock, host, port, username.orElse(""), from.orElse(""));
    }
}