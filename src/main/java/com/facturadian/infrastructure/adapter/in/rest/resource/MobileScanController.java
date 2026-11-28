package com.facturadian.infrastructure.adapter.in.rest.resource;

import com.facturadian.application.port.in.ProductUseCase;
import com.facturadian.application.port.in.ScanSessionUseCase;
import com.facturadian.domain.exception.BusinessException;
import com.facturadian.domain.model.Product;
import com.facturadian.domain.model.ScanReading;
import io.quarkus.qute.Location;
import io.quarkus.qute.Template;
import io.quarkus.qute.TemplateInstance;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Map;
import java.util.Optional;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * Lado del celular (ruta pública: se entra con el token del QR). Solo puede enviar códigos al computador
 * vinculado; no da acceso a nada más de la aplicación.
 */
@Path("/m")
@Tag(name = "Escáner móvil", description = "Página del celular vinculado por QR; solo envía códigos leídos")
public class MobileScanController {

    public record ReadRequest(String code) {}

    public record ReadResult(boolean ok, boolean found, String name, String code) {}

    @Inject
    ScanSessionUseCase sessions;

    @Inject
    ProductUseCase products;

    @Inject
    @Location("scan/phone")
    Template phoneTemplate;

    @GET
    @Path("/{token}")
    @Produces(MediaType.TEXT_HTML)
    @Operation(summary = "Pantalla del celular", description = "Abre la cámara y envía cada código leído al computador vinculado")
    public TemplateInstance page(@PathParam("token") String token) {
        return phoneTemplate.data("token", token).data("valid", sessions.isActive(token));
    }

    @POST
    @Path("/{token}/ping")
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "Latido del celular", description = "Indica al computador que el celular sigue conectado")
    public Response ping(@PathParam("token") String token) {
        return sessions.phonePing(token) ? Response.ok(Map.of("ok", true)).build() : gone();
    }

    @POST
    @Path("/{token}/lectura")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "Enviar un código leído", description = "Valida el código y lo deja disponible para el computador vinculado")
    public Response read(@PathParam("token") String token, ReadRequest body) {
        try {
            Optional<ScanReading> reading = sessions.submit(token, body == null ? null : body.code());
            if (reading.isEmpty()) {
                return gone();
            }
            String code = reading.get().code();
            Product hit = products.searchProducts(code).stream()
                    .filter(p -> p.getCode().equalsIgnoreCase(code))
                    .findFirst()
                    .orElse(null);
            return Response.ok(new ReadResult(true, hit != null, hit == null ? null : hit.getName(), code)).build();
        } catch (BusinessException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", e.getMessage())).build();
        }
    }

    private static Response gone() {
        return Response.status(Response.Status.NOT_FOUND).entity(Map.of("error", "Vinculación vencida")).build();
    }
}