package com.facturadian.domain.model;

import com.facturadian.domain.exception.BusinessException;
import java.math.BigDecimal;

/** Producto del catálogo. El cajero lo encuentra por código de barras o por nombre. */
public class Product {
    public static final BigDecimal MAX_PRICE = new BigDecimal("10000000000");
    public static final int MAX_CATEGORY_LENGTH = 40;

    private Long id;
    private String code;
    private String name;
    private BigDecimal unitPrice;
    private String category;
    private boolean active = true;

    public Product() {}

    public Product(String code, String name, BigDecimal unitPrice) {
        this.code = code;
        this.name = name;
        this.unitPrice = unitPrice;
    }

    /** Regla de negocio: valida los datos del producto. */
    public void validate() {
        if (code == null || code.isBlank()) {
            throw new BusinessException("El código del producto es obligatorio.");
        }
        code = code.trim().toUpperCase();
        if (!code.matches("[A-Z0-9\\-]{3,30}")) {
            throw new BusinessException("El código solo puede tener letras, números y guion (3 a 30 caracteres).");
        }
        if (name == null || name.isBlank()) {
            throw new BusinessException("El nombre del producto es obligatorio.");
        }
        name = name.trim();
        if (name.length() > 150) {
            throw new BusinessException("El nombre del producto no puede superar 150 caracteres.");
        }
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("El precio debe ser mayor que cero.");
        }
        if (unitPrice.scale() > 2) {
            throw new BusinessException("El precio admite máximo 2 decimales.");
        }
        if (unitPrice.compareTo(MAX_PRICE) > 0) {
            throw new BusinessException("El precio supera el máximo permitido.");
        }
        if (category != null) {
            category = category.trim();
            if (category.isEmpty()) {
                category = null;
            } else if (!ProductCategories.isValid(category)) {
                throw new BusinessException("Elige una categoría de la lista.");
            }
        }
    }

    /**
     * Si el código parece un código de barras (EAN-8, UPC-A, EAN-13 o GTIN-14), comprueba el dígito
     * verificador. Se usa solo al registrar, para no romper productos que ya existen.
     */
    public void validateBarcodeChecksum() {
        if (code != null && code.matches("\\d{8}|\\d{12,14}") && !hasValidCheckDigit(code)) {
            throw new BusinessException("El código de barras no es válido (el dígito verificador no coincide). "
                    + "Revisa que esté completo.");
        }
    }

    static boolean hasValidCheckDigit(String digits) {
        int len = digits.length();
        int sum = 0;
        for (int i = 0; i < len - 1; i++) {
            int d = digits.charAt(i) - '0';
            int posFromRight = len - 1 - i;
            sum += (posFromRight % 2 == 1) ? d * 3 : d;
        }
        int check = (10 - sum % 10) % 10;
        return check == digits.charAt(len - 1) - '0';
    }

    public void toggleActive() {
        this.active = !this.active;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}