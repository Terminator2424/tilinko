package com.facturadian.infrastructure.config;

import com.facturadian.application.port.in.BarcodeLookupUseCase;
import com.facturadian.application.port.out.ProductRepositoryPort;
import com.facturadian.application.port.out.ProductSuggestionPort;
import com.facturadian.application.usecase.BarcodeLookupService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

/** Registra el caso de uso de búsqueda por código de barras (la aplicación es Java puro). */
@ApplicationScoped
public class BarcodeLookupConfig {

    @Produces
    @ApplicationScoped
    BarcodeLookupUseCase barcodeLookupUseCase(ProductRepositoryPort repository, ProductSuggestionPort suggestions) {
        return new BarcodeLookupService(repository, suggestions);
    }
}