package com.facturadian.infrastructure.adapter.out.persistence;

import com.facturadian.application.port.out.PasswordResetTokenRepositoryPort;
import com.facturadian.domain.model.PasswordResetToken;
import com.facturadian.infrastructure.adapter.out.persistence.entity.PasswordResetTokenEntity;
import com.facturadian.infrastructure.adapter.out.persistence.mapper.PasswordResetTokenMapper;
import com.facturadian.infrastructure.adapter.out.persistence.repository.PasswordResetTokenPanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.Optional;

@ApplicationScoped
@Transactional
public class PasswordResetTokenRepositoryAdapter implements PasswordResetTokenRepositoryPort {

    @Inject
    PasswordResetTokenPanacheRepository repository;

    @Override
    public PasswordResetToken save(PasswordResetToken token) {
        PasswordResetTokenEntity entity = PasswordResetTokenMapper.toEntity(token);
        if (entity.getId() == null) {
            repository.persist(entity);
        } else {
            entity = repository.getEntityManager().merge(entity);
        }
        return PasswordResetTokenMapper.toDomain(entity);
    }

    @Override
    public Optional<PasswordResetToken> findByTokenHash(String tokenHash) {
        return repository.find("tokenHash", tokenHash).firstResultOptional().map(PasswordResetTokenMapper::toDomain);
    }

    @Override
    public void invalidateOpenTokens(String email, LocalDateTime now) {
        repository.update("usedAt = ?1 where email = ?2 and usedAt is null", now, email);
    }

    @Override
    public long countCreatedSince(String email, LocalDateTime since) {
        return repository.count("email = ?1 and createdAt >= ?2", email, since);
    }

    @Override
    public void deleteExpiredBefore(LocalDateTime limit) {
        repository.delete("expiresAt < ?1", limit);
    }
}