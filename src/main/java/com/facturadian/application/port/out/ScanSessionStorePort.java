package com.facturadian.application.port.out;

import com.facturadian.domain.model.ScanSession;
import java.util.Optional;
import java.util.function.Predicate;

public interface ScanSessionStorePort {
    void save(ScanSession session);
    Optional<ScanSession> findByToken(String token);
    Optional<ScanSession> findByOwner(String owner);
    void delete(String token);
    void purge(Predicate<ScanSession> expired);
}