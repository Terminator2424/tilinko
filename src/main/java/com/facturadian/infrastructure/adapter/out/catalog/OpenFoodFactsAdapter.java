package com.facturadian.infrastructure.adapter.out.catalog;

import com.facturadian.application.port.out.ProductSuggestionPort;
import com.facturadian.domain.model.ProductSuggestion;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Sugiere nombre, marca y categoría desde Open Food Facts (alimentos y productos empacados).
 * Si no hay internet falla rápido y se pausa 60 s para no hacer esperar al usuario.
 */
@ApplicationScoped
public class OpenFoodFactsAdapter implements ProductSuggestionPort {

    private static final Logger LOG = Logger.getLogger(OpenFoodFactsAdapter.class);
    private static final long PAUSE_MS = 60_000;

    private static final Set<String> LICORES = Set.of("en:alcoholic-beverages", "en:beers", "en:wines", "en:spirits");
    private static final Set<String> SNACKS = Set.of("en:snacks", "en:salty-snacks", "en:sweet-snacks",
            "en:chips-and-fries", "en:crisps", "en:confectioneries", "en:chocolates", "en:candies");
    private static final Set<String> LACTEOS = Set.of("en:dairies", "en:milks", "en:cheeses", "en:yogurts", "en:eggs");
    private static final Set<String> CARNES = Set.of("en:meats", "en:fishes", "en:seafood", "en:poultries");
    private static final Set<String> PANADERIA = Set.of("en:breads", "en:pastries", "en:biscuits", "en:cakes");
    private static final Set<String> FRUTAS = Set.of("en:fruits", "en:vegetables");
    private static final Set<String> BEBIDAS = Set.of("en:beverages", "en:waters", "en:sodas",
            "en:juices-and-nectars", "en:non-alcoholic-beverages", "en:carbonated-drinks");

    @ConfigProperty(name = "app.lookup.enabled", defaultValue = "true")
    boolean enabled;

    @ConfigProperty(name = "app.lookup.base-url", defaultValue = "https://world.openfoodfacts.org")
    String baseUrl;

    @ConfigProperty(name = "app.lookup.contact", defaultValue = "sin-contacto")
    String contact;

    @ConfigProperty(name = "app.lookup.timeout-ms", defaultValue = "3000")
    long timeoutMs;

    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(1500))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private volatile long pausedUntil = 0;

    @Override
    public Lookup findByBarcode(String code) {
        if (!enabled) {
            return new Lookup(Status.DISABLED, null);
        }
        if (code == null || !code.matches("\\d{8,14}")) {
            return new Lookup(Status.NOT_FOUND, null);
        }
        long now = System.currentTimeMillis();
        if (now < pausedUntil) {
            return new Lookup(Status.UNAVAILABLE, null);
        }
        String query = code.length() == 12 ? "0" + code : code;
        URI uri = URI.create(baseUrl + "/api/v2/product/" + query
                + ".json?fields=code,product_name,product_name_es,brands,quantity,categories_tags,image_front_small_url");
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofMillis(timeoutMs))
                .header("User-Agent", "FacturaDIAN/1.0 (" + contact + ")")
                .header("Accept", "application/json")
                .GET()
                .build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 404) {
                return new Lookup(Status.NOT_FOUND, null);
            }
            if (response.statusCode() != 200) {
                pausedUntil = now + PAUSE_MS;
                return new Lookup(Status.UNAVAILABLE, null);
            }
            JsonNode root = mapper.readTree(response.body());
            if (root.path("status").asInt(0) != 1) {
                return new Lookup(Status.NOT_FOUND, null);
            }
            JsonNode product = root.path("product");
            String name = text(product, "product_name_es");
            if (name.isBlank()) {
                name = text(product, "product_name");
            }
            if (name.isBlank()) {
                return new Lookup(Status.NOT_FOUND, null);
            }
            String brand = text(product, "brands");
            int comma = brand.indexOf(',');
            if (comma > 0) {
                brand = brand.substring(0, comma).trim();
            }
            String quantity = text(product, "quantity");
            StringBuilder full = new StringBuilder(name);
            if (!brand.isBlank() && !name.toLowerCase(Locale.ROOT).contains(brand.toLowerCase(Locale.ROOT))) {
                full.append(' ').append(brand);
            }
            if (!quantity.isBlank()) {
                full.append(' ').append(quantity);
            }
            String finalName = full.length() > 150 ? full.substring(0, 150) : full.toString();
            String image = text(product, "image_front_small_url");
            return new Lookup(Status.FOUND, new ProductSuggestion(
                    code, finalName, brand, guessCategory(product.path("categories_tags")),
                    image.startsWith("https://") ? image : null, "Open Food Facts"));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Lookup(Status.UNAVAILABLE, null);
        } catch (IOException | RuntimeException e) {
            pausedUntil = now + PAUSE_MS;
            LOG.debugf("Open Food Facts no disponible: %s", e.toString());
            return new Lookup(Status.UNAVAILABLE, null);
        }
    }

    private static String text(JsonNode node, String field) {
        return node.path(field).asText("").trim();
    }

    /** Pista, no certeza: el administrador puede cambiarla en el formulario. */
    private static String guessCategory(JsonNode tags) {
        Set<String> found = new HashSet<>();
        if (tags != null && tags.isArray()) {
            tags.forEach(t -> found.add(t.asText("")));
        }
        if (anyIn(found, LICORES)) return "Licores y cervezas";
        if (anyIn(found, SNACKS)) return "Snacks y dulces";
        if (anyIn(found, LACTEOS)) return "Lácteos y huevos";
        if (anyIn(found, CARNES)) return "Carnes y pescados";
        if (anyIn(found, PANADERIA)) return "Panadería y pastelería";
        if (anyIn(found, FRUTAS)) return "Frutas y verduras";
        if (anyIn(found, BEBIDAS)) return "Bebidas sin alcohol";
        return "Alimentos y despensa";
    }

    private static boolean anyIn(Set<String> found, Set<String> wanted) {
        for (String tag : found) {
            if (wanted.contains(tag)) {
                return true;
            }
        }
        return false;
    }
}