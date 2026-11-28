package com.facturadian.domain.model;

/** Un código leído por el celular. seq crece de uno en uno dentro de la vinculación. */
public record ScanReading(long seq, String code, long atEpochMs) {
}