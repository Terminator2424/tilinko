package com.facturadian.infrastructure.adapter.in.rest.resource;

import static com.facturadian.infrastructure.adapter.in.rest.resource.ViewSupport.redirect;
import static com.facturadian.infrastructure.adapter.in.rest.resource.ViewSupport.withMessages;

import com.facturadian.application.port.in.ProductUseCase;
import com.facturadian.domain.exception.BusinessException;
import com.facturadian.domain.model.Product;
import com.facturadian.domain.model.ProductCategories;
import com.facturadian.domain.model.ProductPage;
import com.facturadian.infrastructure.adapter.in.rest.dto.ProductDto;
import com.facturadian.infrastructure.adapter.in.rest.mapper.ProductDtoMapper;
import io.quarkus.qute.Location;
import io.quarkus.qute.Template;
import io.quarkus.qute.TemplateInstance;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/productos")
@Tag(name = "Productos", description = "Catálogo de productos y búsqueda para el cajero")
public class ProductController {

    private static final int PAGE_SIZE = 15;

    @Inject
    ProductUseCase productUseCase;

    @Inject
    SecurityIdentity identity;

    @Inject
    @Location("product/list")
    Template listTemplate;

    @Inject
    @Location("product/form")
    Template formTemplate;

    @GET
    @Produces(MediaType.TEXT_HTML)
    @Operation(summary = "Catálogo de productos", description = "Lista paginada con búsqueda y filtros por categoría y estado")
    public TemplateInstance list(@QueryParam("q") String q,
                                 @QueryParam("category") String category,
                                 @QueryParam("status") String status,
                                 @QueryParam("page") @DefaultValue("1") int page,
                                 @QueryParam("success") String success,
                                 @QueryParam("error") String error) {
        String safeStatus = status == null ? "" : status;
        Boolean active = switch (safeStatus) {
            case "activos" -> Boolean.TRUE;
            case "inactivos" -> Boolean.FALSE;
            default -> null;
        };
        ProductPage result = productUseCase.listProductsPage(q, category, active, Math.max(page, 1) - 1, PAGE_SIZE);
        int current = result.page() + 1;
        int totalPages = result.totalPages();

        StringBuilder base = new StringBuilder();
        addParam(base, "q", q);
        addParam(base, "category", category);
        addParam(base, "status", safeStatus);

        TemplateInstance template = listTemplate
                .data("products", result.items())
                .data("total", result.total())
                .data("currentPage", current)
                .data("totalPages", totalPages)
                .data("hasPrev", current > 1)
                .data("hasNext", current < totalPages)
                .data("prevPage", current - 1)
                .data("nextPage", current + 1)
                .data("baseQuery", base.toString())
                .data("q", nullToEmpty(q))
                .data("category", nullToEmpty(category))
                .data("status", safeStatus)
                .data("categories", productUseCase.listCategories())
                .data("isAdmin", identity.hasRole("admin"));
        return withMessages(template, success, error);
    }

    @GET
    @Path("/buscar")
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "Buscar productos", description = "Por código de barras o por el inicio del nombre (máximo 8 resultados activos)")
    public List<ProductDto> search(@QueryParam("q") String q) {
        return productUseCase.searchProducts(q).stream().map(ProductDtoMapper::toDto).toList();
    }

    @GET
    @Path("/nuevo")
    @RolesAllowed("admin")
    @Produces(MediaType.TEXT_HTML)
    @Operation(summary = "Formulario de nuevo producto", description = "Solo el administrador. Acepta ?code= para precargar un código")
    public TemplateInstance newForm(@QueryParam("code") String code,
                                    @QueryParam("name") String name,
                                    @QueryParam("unitPrice") String unitPrice,
                                    @QueryParam("category") String category,
                                    @QueryParam("success") String success,
                                    @QueryParam("error") String error) {
        TemplateInstance template = formTemplate
                .data("editing", false)
                .data("action", "/productos/crear")
                .data("code", nullToEmpty(code))
                .data("name", nullToEmpty(name))
                .data("unitPrice", nullToEmpty(unitPrice))
                .data("category", nullToEmpty(category))
                .data("categories", productUseCase.listCategories())
                .data("allCategories", ProductCategories.ALL);
        return withMessages(template, success, error);
    }

    @GET
    @Path("/{id}/editar")
    @RolesAllowed("admin")
    @Produces(MediaType.TEXT_HTML)
    @Operation(summary = "Formulario de edición", description = "Solo el administrador. El código no se puede cambiar")
    public TemplateInstance editForm(@PathParam("id") Long id,
                                     @QueryParam("name") String name,
                                     @QueryParam("unitPrice") String unitPrice,
                                     @QueryParam("category") String category,
                                     @QueryParam("success") String success,
                                     @QueryParam("error") String error) {
        Product product;
        try {
            product = productUseCase.getProduct(id);
        } catch (BusinessException e) {
            throw new NotFoundException();
        }
        boolean retry = error != null && !error.isBlank();
        TemplateInstance template = formTemplate
                .data("editing", true)
                .data("action", "/productos/" + id + "/editar")
                .data("code", product.getCode())
                .data("name", retry ? nullToEmpty(name) : product.getName())
                .data("unitPrice", retry ? nullToEmpty(unitPrice) : product.getUnitPrice().toPlainString())
                .data("category", retry ? nullToEmpty(category) : nullToEmpty(product.getCategory()))
                .data("categories", productUseCase.listCategories())
                .data("allCategories", ProductCategories.ALL);
        return withMessages(template, success, error);
    }

    @POST
    @Path("/crear")
    @RolesAllowed("admin")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Operation(summary = "Registrar producto", description = "Valida el código (único), el nombre, el precio y la categoría")
    public Response create(@FormParam("code") String code,
                           @FormParam("name") String name,
                           @FormParam("unitPrice") String unitPrice,
                           @FormParam("category") String category) {
        try {
            Product product = new Product(code, name, parsePrice(unitPrice));
            product.setCategory(category);
            Product saved = productUseCase.createProduct(product);
            // Vuelve al formulario vacío para registrar el siguiente producto.
            return redirect("/productos/nuevo", "Producto \"" + saved.getName() + "\" registrado correctamente.", null);
        } catch (BusinessException e) {
            return backTo("/productos/nuevo", e.getMessage(), code, name, unitPrice, category);
        }
    }

    @POST
    @Path("/{id}/editar")
    @RolesAllowed("admin")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Operation(summary = "Modificar producto", description = "Solo el administrador: cambia nombre, precio y categoría (el código no cambia)")
    public Response update(@PathParam("id") Long id,
                           @FormParam("name") String name,
                           @FormParam("unitPrice") String unitPrice,
                           @FormParam("category") String category) {
        try {
            Product saved = productUseCase.updateProduct(id, name, parsePrice(unitPrice), category);
            return redirect("/productos", "Producto \"" + saved.getName() + "\" actualizado.", null);
        } catch (BusinessException e) {
            return backTo("/productos/" + id + "/editar", e.getMessage(), null, name, unitPrice, category);
        }
    }

    @POST
    @Path("/{id}/estado")
    @RolesAllowed("admin")
    @Operation(summary = "Activar o desactivar producto", description = "Un producto inactivo no aparece en la búsqueda ni se puede vender")
    public Response toggle(@PathParam("id") Long id) {
        try {
            Product product = productUseCase.toggleActive(id);
            return redirect("/productos",
                    "Producto \"" + product.getName() + "\" " + (product.isActive() ? "activado." : "desactivado."), null);
        } catch (BusinessException e) {
            return redirect("/productos", null, e.getMessage());
        }
    }

    private static BigDecimal parsePrice(String raw) {
        String s = raw == null ? "" : raw.trim();
        if (s.contains(",") && !s.contains(".")) {
            s = s.replace(",", ".");
        }
        try {
            return new BigDecimal(s);
        } catch (NumberFormatException e) {
            throw new BusinessException("El precio no es un número válido.");
        }
    }

    private static Response backTo(String path, String error, String code, String name, String unitPrice, String category) {
        StringBuilder url = new StringBuilder(path).append('?');
        addParam(url, "error", error);
        addParam(url, "code", code);
        addParam(url, "name", name);
        addParam(url, "unitPrice", unitPrice);
        addParam(url, "category", category);
        return Response.seeOther(URI.create(url.toString())).build();
    }

    private static void addParam(StringBuilder sb, String key, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        if (sb.length() > 0 && sb.charAt(sb.length() - 1) != '?') {
            sb.append('&');
        }
        sb.append(key).append('=').append(URLEncoder.encode(value, StandardCharsets.UTF_8));
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}