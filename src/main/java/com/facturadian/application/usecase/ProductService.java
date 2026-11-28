package com.facturadian.application.usecase;

import com.facturadian.application.port.in.ProductUseCase;
import com.facturadian.application.port.out.ProductRepositoryPort;
import com.facturadian.domain.exception.BusinessException;
import com.facturadian.domain.model.Barcode;
import com.facturadian.domain.model.Product;
import com.facturadian.domain.model.ProductPage;
import java.math.BigDecimal;
import java.util.List;

public class ProductService implements ProductUseCase {

    private static final int SEARCH_LIMIT = 8;
    private static final int MAX_PAGE_SIZE = 100;

    private final ProductRepositoryPort repository;

    public ProductService(ProductRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    public Product createProduct(Product product) {
        if (product == null) {
            throw new BusinessException("El producto es obligatorio.");
        }
        product.validate();
        product.validateBarcodeChecksum();
        if (Barcode.variants(product.getCode()).stream().anyMatch(v -> repository.findByCode(v).isPresent())) {
            throw new BusinessException("Ya existe un producto con el código " + product.getCode() + ".");
        }
        product.setActive(true);
        return repository.save(product);
    }

    @Override
    public Product getProduct(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new BusinessException("Producto no encontrado."));
    }

    @Override
    public List<Product> listProducts() {
        return repository.findAll();
    }

    @Override
    public List<Product> listActiveProducts() {
        return repository.findAll().stream().filter(Product::isActive).toList();
    }

    @Override
    public ProductPage listProductsPage(String query, String category, Boolean active, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        int safePage = Math.max(page, 0);
        String q = blankToNull(query);
        String c = blankToNull(category);
        ProductPage result = repository.findPage(q, c, active, safePage, safeSize);
        if (result.items().isEmpty() && result.total() > 0) {
            int last = (int) ((result.total() - 1) / safeSize);
            result = repository.findPage(q, c, active, last, safeSize);
        }
        return result;
    }

    @Override
    public List<String> listCategories() {
        return repository.findCategories();
    }

    @Override
    public List<Product> searchProducts(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        return repository.search(query.trim(), SEARCH_LIMIT);
    }

    @Override
    public Product toggleActive(Long id) {
        Product product = getProduct(id);
        product.toggleActive();
        return repository.save(product);
    }

    @Override
    public Product updateProduct(Long id, String name, BigDecimal unitPrice, String category) {
        Product product = getProduct(id);
        product.setName(name);
        product.setUnitPrice(unitPrice);
        product.setCategory(category);
        product.validate();
        return repository.save(product);
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}