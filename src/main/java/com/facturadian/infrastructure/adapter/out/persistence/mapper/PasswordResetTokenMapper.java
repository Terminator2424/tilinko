package com.facturadian.infrastructure.adapter.out.persistence.mapper;

import com.facturadian.domain.model.PasswordResetToken;
import com.facturadian.infrastructure.adapter.out.persistence.entity.PasswordResetTokenEntity;

public final class PasswordResetTokenMapper {
    private PasswordResetTokenMapper() {}

    public static PasswordResetToken toDomain(PasswordResetTokenEntity e) {
        if (e == null) return null;
        PasswordResetToken t = new PasswordResetToken();
        t.setId(e.getId());
        t.setEmail(e.getEmail());
        t.setTokenHash(e.getTokenHash());
        t.setCreatedAt(e.getCreatedAt());
        t.setExpiresAt(e.getExpiresAt());
        t.setUsedAt(e.getUsedAt());
        return t;
    }

    public static PasswordResetTokenEntity toEntity(PasswordResetToken d) {
        if (d == null) return null;
        PasswordResetTokenEntity e = new PasswordResetTokenEntity();
        e.setId(d.getId());
        e.setEmail(d.getEmail());
        e.setTokenHash(d.getTokenHash());
        e.setCreatedAt(d.getCreatedAt());
        e.setExpiresAt(d.getExpiresAt());
        e.setUsedAt(d.getUsedAt());
        return e;
    }
}