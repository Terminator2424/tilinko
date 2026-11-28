package com.facturadian.domain.model;

import java.time.LocalDateTime;

/** Enlace de recuperación de contraseña: se guarda solo el hash, vence y se usa una vez. Java puro. */
public class PasswordResetToken {
    public static final int VALID_MINUTES = 30;

    private Long id;
    private String email;
    private String tokenHash;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    private LocalDateTime usedAt;

    public static PasswordResetToken issue(String email, String tokenHash, LocalDateTime now) {
        PasswordResetToken token = new PasswordResetToken();
        token.email = email;
        token.tokenHash = tokenHash;
        token.createdAt = now;
        token.expiresAt = now.plusMinutes(VALID_MINUTES);
        return token;
    }

    public boolean isUsable(LocalDateTime now) {
        return usedAt == null && expiresAt != null && expiresAt.isAfter(now);
    }

    public void markUsed(LocalDateTime now) {
        this.usedAt = now;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    public LocalDateTime getUsedAt() { return usedAt; }
    public void setUsedAt(LocalDateTime usedAt) { this.usedAt = usedAt; }
}