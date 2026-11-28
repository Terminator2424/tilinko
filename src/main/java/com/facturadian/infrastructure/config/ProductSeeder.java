package com.facturadian.infrastructure.config;

import com.facturadian.application.port.in.ProductUseCase;
import com.facturadian.domain.model.Product;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.math.BigDecimal;

/** Carga un catálogo de ejemplo al iniciar, solo si no hay productos. Los códigos son EAN-13 válidos. */
@ApplicationScoped
public class ProductSeeder {

    @Inject
    ProductUseCase products;

    private int n = 0;

    void onStart(@Observes StartupEvent event) {
        if (!products.listProducts().isEmpty()) {
            return;
        }
        add("Portátil Lenovo", "2500000", "Tecnología y electrónica");
        add("Mouse inalámbrico", "45000", "Tecnología y electrónica");
        add("Teclado mecánico", "180000", "Tecnología y electrónica");
        add("Taladro percutor", "320000", "Ferretería y construcción");
        add("Caja de tornillos x100", "18500", "Ferretería y construcción");
        add("Resma de papel carta", "14000", "Papelería y útiles");
        add("Libro de contabilidad", "38000", "Papelería y útiles");
        add("Libreta de apuntes", "6500", "Papelería y útiles");
        add("Lima triangular", "12000", "Ferretería y construcción");
        add("Lijadora orbital", "210000", "Ferretería y construcción");
        add("Lápiz HB x12", "9000", "Papelería y útiles");
        add("Cuaderno cuadriculado", "8500", "Papelería y útiles");
        add("Hosting anual", "600000", "Servicios");
        add("Dominio .com", "55000", "Servicios");
    }

    private void add(String name, String price, String category) {
        n++;
        String base = "77010000" + String.format("%04d", n); // 12 dígitos
        Product p = new Product(base + checkDigit(base), name, new BigDecimal(price));
        p.setCategory(category);
        products.createProduct(p);
    }

    private static int checkDigit(String twelveDigits) {
        int sum = 0;
        for (int i = 0; i < twelveDigits.length(); i++) {
            int d = twelveDigits.charAt(i) - '0';
            sum += (i % 2 == 0) ? d : d * 3;
        }
        return (10 - sum % 10) % 10;
    }
}