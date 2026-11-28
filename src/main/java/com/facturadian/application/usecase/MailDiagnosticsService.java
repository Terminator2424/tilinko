package com.facturadian.application.usecase;

import com.facturadian.application.port.in.MailDiagnosticsUseCase;
import com.facturadian.application.port.out.EmailSenderPort;
import com.facturadian.domain.exception.BusinessException;
import java.time.LocalDateTime;
import java.util.regex.Pattern;

public class MailDiagnosticsService implements MailDiagnosticsUseCase {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final EmailSenderPort mail;

    public MailDiagnosticsService(EmailSenderPort mail) {
        this.mail = mail;
    }

    @Override
    public MailStatus status() {
        EmailSenderPort.Status s = mail.status();
        return new MailStatus(s.mock(), s.host(), s.port(), s.username(), s.from());
    }

    @Override
    public String sendTest(String to) {
        String address = to == null ? "" : to.trim();
        if (address.length() > 120 || !EMAIL.matcher(address).matches()) {
            throw new BusinessException("Escribe un correo válido.");
        }
        EmailSenderPort.Status s = mail.status();
        String text = "Si ves este mensaje, el envío de correo de FacturaDIAN funciona.\nEnviado: " + LocalDateTime.now() + "\n";
        try {
            mail.send(new EmailSenderPort.Message(address, "Prueba de correo de FacturaDIAN", text,
                    "<p>Si ves este mensaje, el envío de correo de <b>FacturaDIAN</b> funciona.</p><p>Enviado: " + LocalDateTime.now() + "</p>"));
        } catch (RuntimeException e) {
            Throwable root = e;
            while (root.getCause() != null && root.getCause() != root) {
                root = root.getCause();
            }
            throw new BusinessException("No se pudo enviar. " + root.getClass().getSimpleName() + ": " + root.getMessage());
        }
        if (s.mock()) {
            return "Modo simulado (MAIL_MOCK=true): el correo se imprimió en la consola del servidor y no se envió a nadie.";
        }
        return "El servidor SMTP (" + s.host() + ":" + s.port() + ") aceptó el mensaje para " + address
                + ". Revisa la bandeja de entrada y la carpeta de spam. Que el servidor lo acepte no garantiza la entrega.";
    }
}