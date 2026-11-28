package com.facturadian.application.port.in;

import com.facturadian.domain.model.Product;
import com.facturadian.domain.model.ProductSuggestion;

/** Busca un código de barras: primero en el catálogo propio y, si se permite, sugiere datos de un catálogo externo. */
public interface BarcodeLookupUseCase {

    enum External { DISABLED, SKIPPED, NOT_FOUND, UNAVAILABLE, FOUND }

    record Result(Product existing, ProductSuggestion suggestion, External external) {}

    Result lookup(String rawCode, boolean allowExternal);
}