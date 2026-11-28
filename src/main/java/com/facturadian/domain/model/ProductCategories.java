package com.facturadian.domain.model;

import java.util.List;

/** Categorías permitidas para los productos (Java puro). */
public final class ProductCategories {

    public static final List<String> ALL = List.of(
            "Alimentos y despensa",
            "Frutas y verduras",
            "Carnes y pescados",
            "Lácteos y huevos",
            "Panadería y pastelería",
            "Bebidas sin alcohol",
            "Licores y cervezas",
            "Snacks y dulces",
            "Aseo del hogar",
            "Cuidado personal y belleza",
            "Bebés y maternidad",
            "Mascotas",
            "Salud y farmacia",
            "Papelería y útiles",
            "Tecnología y electrónica",
            "Electrodomésticos",
            "Hogar y cocina",
            "Muebles y decoración",
            "Ferretería y construcción",
            "Automotriz",
            "Ropa y calzado",
            "Juguetes y juegos",
            "Deportes y recreación",
            "Jardín y agricultura",
            "Libros y medios",
            "Servicios",
            "Otros");

    private ProductCategories() {}

    public static boolean isValid(String category) {
        return category != null && ALL.contains(category);
    }
}