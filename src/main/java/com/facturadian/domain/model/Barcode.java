package com.facturadian.domain.model;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Reglas de códigos de barras GTIN (Java puro). */
public final class Barcode {

    private static final int[] GTIN_LENGTHS = {8, 12, 13, 14};

    private Barcode() {}

    /** Solo dígitos y longitud de GTIN: EAN-8, UPC-A (12), EAN-13 o GTIN-14. */
    public static boolean isGtin(String code) {
        return code != null && code.matches("\\d{8}|\\d{12,14}");
    }

    /**
     * Códigos equivalentes del mismo producto: un UPC-A de 12 dígitos es un EAN-13 con un cero delante.
     * El primero de la lista es el código recibido. Si no es un GTIN, devuelve solo ese código.
     */
    public static List<String> variants(String code) {
        if (code == null) {
            return List.of();
        }
        String c = code.trim();
        if (!isGtin(c)) {
            return List.of(c);
        }
        String stripped = c.replaceFirst("^0+", "");
        Set<String> out = new LinkedHashSet<>();
        out.add(c);
        if (!stripped.isEmpty()) {
            for (int len : GTIN_LENGTHS) {
                if (len >= stripped.length()) {
                    out.add("0".repeat(len - stripped.length()) + stripped);
                }
            }
        }
        return List.copyOf(out);
    }
}