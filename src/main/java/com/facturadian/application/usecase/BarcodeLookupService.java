package com.facturadian.application.usecase;

import com.facturadian.application.port.in.BarcodeLookupUseCase;
import com.facturadian.application.port.out.ProductRepositoryPort;
import com.facturadian.application.port.out.ProductSuggestionPort;
import com.facturadian.domain.exception.BusinessException;
import com.facturadian.domain.model.Barcode;
import com.facturadian.domain.model.Product;
import java.util.Optional;

public class BarcodeLookupService implements BarcodeLookupUseCase {

    private final ProductRepositoryPort repository;
    private final ProductSuggestionPort suggestions;

    public BarcodeLookupService(ProductRepositoryPort repository, ProductSuggestionPort suggestions) {
        this.repository = repository;
        this.suggestions = suggestions;
    }

    @Override
    public Result lookup(String rawCode, boolean allowExternal) {
        if (rawCode == null || rawCode.isBlank()) {
            throw new BusinessException("Falta el código.");
        }
        String code = rawCode.trim().toUpperCase();
        for (String variant : Barcode.variants(code)) {
            Optional<Product> hit = repository.findByCode(variant);
            if (hit.isPresent()) {
                return new Result(hit.get(), null, External.SKIPPED);
            }
        }
        if (!allowExternal || !Barcode.isGtin(code)) {
            return new Result(null, null, External.SKIPPED);
        }
        ProductSuggestionPort.Lookup found = suggestions.findByBarcode(code);
        return new Result(null, found.suggestion(), External.valueOf(found.status().name()));
    }
}