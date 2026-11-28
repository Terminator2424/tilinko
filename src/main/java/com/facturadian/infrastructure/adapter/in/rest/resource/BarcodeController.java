package com.facturadian.infrastructure.adapter.in.rest.resource;

import com.facturadian.application.port.in.BarcodeLookupUseCase;
import com.facturadian.domain.exception.BusinessException;
import com.facturadian.domain.model.Product;
import com.facturadian.domain.model.ProductSuggestion;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.math.BigDecimal;
import java.util.Map;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** Búsqueda por código de barras: catálogo propio y, solo para el administrador, sugerencia externa. */
@Path("/barcode")
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed({"admin", "cashier"})
@Tag(name = "Código de barras", description = "Busca un producto por código (reconoce UPC-A y EAN-13 equivalentes) y sugiere datos si es nuevo")
public class BarcodeController {

    public record ProductInfo(Long id, String code, String name, BigDecimal unitPrice, String category, boolean active) {}

    public record SuggestionInfo(String code, String name, String category, String imageUrl, String source) {}

    public record LookupDto(boolean exists, ProductInfo product, SuggestionInfo suggestion, String external) {}

    @Inject
    BarcodeLookupUseCase lookup;

    @Inject
    SecurityIdentity identity;

    @GET
    @Path("/{code}")
    @Operation(summary = "Buscar por código de barras",
            description = "external=false evita la consulta externa. Solo el administrador puede disparar la consulta externa")
    public Response find(@PathParam("code") String code,
                         @QueryParam("external") @DefaultValue("true") boolean external) {
        try {
            boolean allowExternal = external && identity.hasRole("admin");
            BarcodeLookupUseCase.Result result = lookup.lookup(code, allowExternal);
            ProductInfo product = result.existing() == null ? null : toInfo(result.existing());
            SuggestionInfo suggestion = result.suggestion() == null ? null : toInfo(result.suggestion());
            return Response.ok(new LookupDto(product != null, product, suggestion, result.external().name())).build();
        } catch (BusinessException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", e.getMessage())).build();
        }
    }

    private static ProductInfo toInfo(Product p) {
        return new ProductInfo(p.getId(), p.getCode(), p.getName(), p.getUnitPrice(), p.getCategory(), p.isActive());
    }

    private static SuggestionInfo toInfo(ProductSuggestion s) {
        return new SuggestionInfo(s.code(), s.name(), s.category(), s.imageUrl(), s.source());
    }
}