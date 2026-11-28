package com.facturadian.application.port.in;

/** Recuperar la contraseña por correo. */
public interface PasswordResetUseCase {

    /**
     * Envía el enlace si el correo pertenece a un cajero. No revela si existe: quien llama debe responder
     * siempre lo mismo. baseUrl es la dirección pública de la app (sin barra final).
     */
    void requestReset(String email, String baseUrl, String clientKey);

    boolean isTokenValid(String rawToken);

    /** Cambia la contraseña con un enlace vigente. Lanza BusinessException si el enlace o la clave no sirven. */
    void resetPassword(String rawToken, String newPassword, String confirm);
}