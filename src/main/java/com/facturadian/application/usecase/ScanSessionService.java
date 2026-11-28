package com.facturadian.application.usecase;

import com.facturadian.application.port.in.ScanSessionUseCase;
import com.facturadian.application.port.out.ScanSessionStorePort;
import com.facturadian.domain.exception.BusinessException;
import com.facturadian.domain.model.ScanReading;
import com.facturadian.domain.model.ScanSession;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;

public class ScanSessionService implements ScanSessionUseCase {

    static final long IDLE_MS = 2L * 60 * 60 * 1000;
    static final long MAX_AGE_MS = 12L * 60 * 60 * 1000;
    static final long PHONE_ONLINE_MS = 12_000;

    private final ScanSessionStorePort store;
    private final SecureRandom random = new SecureRandom();

    public ScanSessionService(ScanSessionStorePort store) {
        this.store = store;
    }

    @Override
    public Pairing openSession(String owner) {
        if (owner == null || owner.isBlank()) {
            throw new BusinessException("Usuario no válido.");
        }
        long now = System.currentTimeMillis();
        store.purge(s -> s.isExpired(now, IDLE_MS, MAX_AGE_MS));
        ScanSession session = store.findByOwner(owner).orElseGet(() -> {
            ScanSession created = new ScanSession(newToken(), owner, now);
            store.save(created);
            return created;
        });
        session.touch(now);
        return new Pairing(session.getToken(), session.isPhoneOnline(now, PHONE_ONLINE_MS));
    }

    @Override
    public Optional<Snapshot> poll(String token, String owner, long afterSeq) {
        long now = System.currentTimeMillis();
        return findActive(token, now)
                .filter(s -> s.getOwner().equals(owner))
                .map(s -> {
                    s.touch(now);
                    return new Snapshot(s.getLastSeq(), s.isPhoneOnline(now, PHONE_ONLINE_MS), s.readingsAfter(afterSeq));
                });
    }

    @Override
    public Optional<ScanReading> submit(String token, String code) {
        long now = System.currentTimeMillis();
        Optional<ScanSession> found = findActive(token, now);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        String clean = sanitize(code);
        ScanSession session = found.get();
        if (!session.allowSubmit(now)) {
            throw new BusinessException("Demasiadas lecturas seguidas. Espera un momento.");
        }
        return Optional.of(session.addReading(clean, now));
    }

    @Override
    public boolean phonePing(String token) {
        long now = System.currentTimeMillis();
        Optional<ScanSession> found = findActive(token, now);
        found.ifPresent(s -> s.markPhoneSeen(now));
        return found.isPresent();
    }

    @Override
    public boolean isActive(String token) {
        return findActive(token, System.currentTimeMillis()).isPresent();
    }

    @Override
    public boolean close(String token, String owner) {
        Optional<ScanSession> found = store.findByToken(token).filter(s -> s.getOwner().equals(owner));
        found.ifPresent(s -> store.delete(s.getToken()));
        return found.isPresent();
    }

    private Optional<ScanSession> findActive(String token, long now) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return store.findByToken(token).filter(s -> !s.isExpired(now, IDLE_MS, MAX_AGE_MS));
    }

    private String newToken() {
        byte[] bytes = new byte[18];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sanitize(String raw) {
        if (raw == null) {
            throw new BusinessException("No llegó ningún código.");
        }
        String code = raw.trim();
        if (code.length() < 3 || code.length() > 64 || !code.matches("[\\x21-\\x7E]+")) {
            throw new BusinessException("El código leído no es válido.");
        }
        return code;
    }
}