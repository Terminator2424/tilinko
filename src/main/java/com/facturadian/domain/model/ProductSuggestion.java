package com.facturadian.domain.model;

/** Datos sugeridos para un producto nuevo a partir de un catálogo externo. El precio nunca viene en el código. */
public record ProductSuggestion(String code, String name, String brand, String category, String imageUrl, String source) {
}