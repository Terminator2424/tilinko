package com.facturadian.infrastructure.config;

import com.facturadian.application.port.in.MailDiagnosticsUseCase;
import com.facturadian.application.port.in.PasswordResetUseCase;
import com.facturadian.application.port.in.UserUseCase;
import com.facturadian.application.port.out.EmailSenderPort;
import com.facturadian.application.port.out.PasswordResetTokenRepositoryPort;
import com.facturadian.application.port.out.UserRepositoryPort;
import com.facturadian.application.usecase.MailDiagnosticsService;
import com.facturadian.application.usecase.PasswordResetService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

/** Registra los casos de uso de recuperación de contraseña y de prueba de correo (la aplicación es Java puro). */
@ApplicationScoped
public class PasswordResetConfig {

    @Produces
    @ApplicationScoped
    PasswordResetUseCase passwordResetUseCase(UserRepositoryPort users, UserUseCase userUseCase,
                                              PasswordResetTokenRepositoryPort tokens, EmailSenderPort mail) {
        return new PasswordResetService(users, userUseCase, tokens, mail);
    }

    @Produces
    @ApplicationScoped
    MailDiagnosticsUseCase mailDiagnosticsUseCase(EmailSenderPort mail) {
        return new MailDiagnosticsService(mail);
    }
}