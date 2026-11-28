package com.facturadian.application.port.out;

import com.facturadian.domain.model.Product;
import com.facturadian.domain.model.ProductPage;
import java.util.List;
import java.util.Optional;

public interface ProductRepositoryPort {
    Product save(Product product);
    Optional<Product> findById(Long id);
    Optional<Product> findByCode(String code);
    List<Product> findAll();
    List<Product> search(String query, int limit);
    ProductPage findPage(String query, String category, Boolean active, int page, int size);
    List<String> findCategories();
}