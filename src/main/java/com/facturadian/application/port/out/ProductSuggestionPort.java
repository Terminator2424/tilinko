package com.facturadian.application.port.out;

import com.facturadian.domain.model.ProductSuggestion;

/** Catálogo externo de productos por código de barras (opcional: puede no haber internet). */
public interface ProductSuggestionPort {

    enum Status { DISABLED, NOT_FOUND, UNAVAILABLE, FOUND }

    record Lookup(Status status, ProductSuggestion suggestion) {}

    Lookup findByBarcode(String code);
}