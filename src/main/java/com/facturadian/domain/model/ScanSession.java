package com.facturadian.domain.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Vinculación entre un computador (cajero o administrador) y un celular que lee códigos con la cámara. Java puro. */
public class ScanSession {
    public static final int MAX_READINGS = 200;
    public static final int MAX_READINGS_PER_SECOND = 8;

    private final String token;
    private final String owner;
    private final long createdAt;
    private long lastActivityAt;
    private long phoneSeenAt;
    private long lastSeq;
    private long windowStart;
    private int windowCount;
    private final Deque<ScanReading> readings = new ArrayDeque<>();

    public ScanSession(String token, String owner, long now) {
        this.token = token;
        this.owner = owner;
        this.createdAt = now;
        this.lastActivityAt = now;
    }

    public String getToken() { return token; }

    public String getOwner() { return owner; }

    public synchronized void touch(long now) { lastActivityAt = now; }

    public synchronized void markPhoneSeen(long now) {
        phoneSeenAt = now;
        lastActivityAt = now;
    }

    public synchronized boolean isPhoneOnline(long now, long windowMs) {
        return phoneSeenAt > 0 && now - phoneSeenAt <= windowMs;
    }

    public synchronized boolean isExpired(long now, long idleMs, long maxAgeMs) {
        return now - lastActivityAt > idleMs || now - createdAt > maxAgeMs;
    }

    /** Límite de velocidad: evita que alguien con el enlace inunde al computador. */
    public synchronized boolean allowSubmit(long now) {
        if (now - windowStart >= 1000) {
            windowStart = now;
            windowCount = 0;
        }
        windowCount++;
        return windowCount <= MAX_READINGS_PER_SECOND;
    }

    public synchronized ScanReading addReading(String code, long now) {
        lastSeq++;
        ScanReading reading = new ScanReading(lastSeq, code, now);
        readings.addLast(reading);
        while (readings.size() > MAX_READINGS) {
            readings.removeFirst();
        }
        phoneSeenAt = now;
        lastActivityAt = now;
        return reading;
    }

    public synchronized long getLastSeq() { return lastSeq; }

    public synchronized List<ScanReading> readingsAfter(long afterSeq) {
        List<ScanReading> out = new ArrayList<>();
        for (ScanReading r : readings) {
            if (r.seq() > afterSeq) {
                out.add(r);
            }
        }
        return out;
    }
}