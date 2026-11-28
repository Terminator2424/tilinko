package com.facturadian.application.port.in;

import com.facturadian.domain.model.Product;
import com.facturadian.domain.model.ProductPage;
import java.math.BigDecimal;
import java.util.List;

public interface ProductUseCase {
    Product createProduct(Product product);
    Product getProduct(Long id);
    List<Product> listProducts();
    List<Product> listActiveProducts();
    /** Catálogo paginado (page empieza en 0). Filtros opcionales: texto, categoría y estado. */
    ProductPage listProductsPage(String query, String category, Boolean active, int page, int size);
    /** Categorías que ya existen, para el filtro y las sugerencias del formulario. */
    List<String> listCategories();
    /** Busca por código de barras o por el inicio del nombre (ej. "li" encuentra "Libro"). */
    List<Product> searchProducts(String query);
    Product toggleActive(Long id);
    Product updateProduct(Long id, String name, BigDecimal unitPrice, String category);
}