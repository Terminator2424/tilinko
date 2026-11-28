package com.facturadian.infrastructure.adapter.in.rest.resource;

import com.facturadian.application.port.in.ScanSessionUseCase;
import com.facturadian.infrastructure.config.LanAddress;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** Lado del computador: abre la vinculación (QR) y recoge los códigos que lee el celular. */
@Path("/escaner")
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed({"admin", "cashier"})
@Tag(name = "Escáner", description = "Vinculación del celular como escáner mediante código QR")
public class ScanController {

    public record PairingDto(String token, boolean phoneOnline, boolean ready, String phoneUrl) {}

    public record ReadingDto(long seq, String code, long ageMs) {}

    public record PollDto(long lastSeq, boolean phoneOnline, List<ReadingDto> readings) {}

    @Inject
    ScanSessionUseCase sessions;

    @Inject
    SecurityIdentity identity;

    @ConfigProperty(name = "quarkus.http.host", defaultValue = "localhost")
    String host;

    @ConfigProperty(name = "quarkus.http.ssl-port", defaultValue = "8443")
    int sslPort;

    @ConfigProperty(name = "quarkus.http.ssl.certificate.key-store-file")
    Optional<String> keyStoreFile;

    @ConfigProperty(name = "app.lan-ip")
    Optional<String> lanIp;

    @ConfigProperty(name = "app.public-base-url")
    Optional<String> publicBaseUrl;

    @POST
    @Path("/sesion")
    @Operation(summary = "Abrir vinculación", description = "Devuelve el token y el enlace que va dentro del QR (null si el servidor no es accesible desde el celular)")
    public PairingDto open() {
        ScanSessionUseCase.Pairing pairing = sessions.openSession(owner());
        String base = baseUrl();
        String phoneUrl = base == null ? null : base + "/m/" + pairing.token();
        return new PairingDto(pairing.token(), pairing.phoneOnline(), phoneUrl != null, phoneUrl);
    }

    @GET
    @Path("/sesion/{token}/lecturas")
    @Operation(summary = "Recoger lecturas del celular", description = "Devuelve los códigos posteriores a 'desde' y si el celular está conectado")
    public Response poll(@PathParam("token") String token, @QueryParam("desde") @DefaultValue("0") long desde) {
        long now = System.currentTimeMillis();
        return sessions.poll(token, owner(), Math.max(desde, 0))
                .map(s -> Response.ok(new PollDto(
                        s.lastSeq(),
                        s.phoneOnline(),
                        s.readings().stream()
                                .map(r -> new ReadingDto(r.seq(), r.code(), Math.max(0, now - r.atEpochMs())))
                                .toList())).build())
                .orElseGet(ScanController::notFound);
    }

    @DELETE
    @Path("/sesion/{token}")
    @Operation(summary = "Desvincular el celular", description = "Invalida el enlace del QR")
    public Map<String, Boolean> close(@PathParam("token") String token) {
        return Map.of("ok", sessions.close(token, owner()));
    }

    private String owner() {
        return identity.getPrincipal().getName();
    }

    private static Response notFound() {
        return Response.status(Response.Status.NOT_FOUND).entity(Map.of("error", "Vinculación vencida")).build();
    }

    /** URL base que el celular puede abrir, o null si el servidor solo escucha en este computador. */
    private String baseUrl() {
        if (publicBaseUrl.isPresent() && !publicBaseUrl.get().isBlank()) {
            String url = publicBaseUrl.get().trim();
            return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
        }
        boolean lanMode = keyStoreFile.isPresent() && !isLoopback(host);
        if (!lanMode) {
            return null;
        }
        return lanIp.filter(s -> !s.isBlank())
                .or(LanAddress::find)
                .map(ip -> "https://" + ip + ":" + sslPort)
                .orElse(null);
    }

    private static boolean isLoopback(String h) {
        return h == null || "127.0.0.1".equals(h) || "localhost".equalsIgnoreCase(h) || "::1".equals(h);
    }
}