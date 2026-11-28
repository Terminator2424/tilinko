package com.facturadian.application.port.in;

import com.facturadian.domain.model.ScanReading;
import java.util.List;
import java.util.Optional;

/** Vincular un celular como escáner: el computador abre la vinculación y recoge lo que el celular lee. */
public interface ScanSessionUseCase {

    record Pairing(String token, boolean phoneOnline) {}

    record Snapshot(long lastSeq, boolean phoneOnline, List<ScanReading> readings) {}

    /** Devuelve la vinculación activa del usuario o crea una nueva. */
    Pairing openSession(String owner);

    /** Lecturas posteriores a afterSeq. Vacío si la vinculación no existe, venció o es de otro usuario. */
    Optional<Snapshot> poll(String token, String owner, long afterSeq);

    /** Lo llama el celular. Vacío si la vinculación no existe o venció. Lanza BusinessException si el código no es válido. */
    Optional<ScanReading> submit(String token, String code);

    /** Latido del celular (para mostrar "celular conectado"). */
    boolean phonePing(String token);

    boolean isActive(String token);

    boolean close(String token, String owner);
}