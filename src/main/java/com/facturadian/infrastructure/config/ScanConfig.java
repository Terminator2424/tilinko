package com.facturadian.infrastructure.config;

import com.facturadian.application.port.in.ScanSessionUseCase;
import com.facturadian.application.port.out.ScanSessionStorePort;
import com.facturadian.application.usecase.ScanSessionService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

/** Registra el caso de uso de vinculación del celular (la aplicación es Java puro). */
@ApplicationScoped
public class ScanConfig {

    @Produces
    @ApplicationScoped
    ScanSessionUseCase scanSessionUseCase(ScanSessionStorePort store) {
        return new ScanSessionService(store);
    }
}