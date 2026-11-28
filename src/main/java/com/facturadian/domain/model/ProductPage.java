package com.facturadian.domain.model;

import java.util.List;

/** Una página de resultados del catálogo (page empieza en 0). */
public record ProductPage(List<Product> items, long total, int page, int size) {

    public int totalPages() {
        return (int) Math.max(1, Math.ceil((double) total / size));
    }
}