package com.facturadian.application.port.out;

import com.facturadian.domain.model.PasswordResetToken;
import java.time.LocalDateTime;
import java.util.Optional;

public interface PasswordResetTokenRepositoryPort {
    PasswordResetToken save(PasswordResetToken token);
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);
    /** Marca como usados todos los enlaces abiertos de ese correo. */
    void invalidateOpenTokens(String email, LocalDateTime now);
    long countCreatedSince(String email, LocalDateTime since);
    void deleteExpiredBefore(LocalDateTime limit);
}