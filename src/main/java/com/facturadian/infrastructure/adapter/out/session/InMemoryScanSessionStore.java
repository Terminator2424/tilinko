package com.facturadian.infrastructure.adapter.out.session;

import com.facturadian.application.port.out.ScanSessionStorePort;
import com.facturadian.domain.model.ScanSession;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/** Guarda las vinculaciones en memoria (un solo servidor). Para varios servidores se cambia por Redis o base de datos. */
@ApplicationScoped
public class InMemoryScanSessionStore implements ScanSessionStorePort {

    private final Map<String, ScanSession> sessions = new ConcurrentHashMap<>();

    @Override
    public void save(ScanSession session) {
        sessions.put(session.getToken(), session);
    }

    @Override
    public Optional<ScanSession> findByToken(String token) {
        return token == null ? Optional.empty() : Optional.ofNullable(sessions.get(token));
    }

    @Override
    public Optional<ScanSession> findByOwner(String owner) {
        return sessions.values().stream().filter(s -> s.getOwner().equals(owner)).findFirst();
    }

    @Override
    public void delete(String token) {
        sessions.remove(token);
    }

    @Override
    public void purge(Predicate<ScanSession> expired) {
        sessions.values().removeIf(expired);
    }
}