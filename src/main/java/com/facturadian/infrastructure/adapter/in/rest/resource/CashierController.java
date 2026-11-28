package com.facturadian.infrastructure.adapter.in.rest.resource;

import com.facturadian.application.port.in.UserUseCase;
import io.quarkus.qute.Location;
import io.quarkus.qute.Template;
import io.quarkus.qute.TemplateData;
import io.quarkus.qute.TemplateInstance;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.net.URI;

@Path("/cajeros")
@RolesAllowed("admin")
public class CashierController {

    @TemplateData
    public record Row(Long id, String username, String fullName, boolean active) {}

    @Inject
    UserUseCase users;

    @Inject
    @Location("cashier/list")
    Template list;

    @GET
    @Produces(MediaType.TEXT_HTML)
    public TemplateInstance page() {
        return list.data("cashiers", users.listCashiers().stream()
                .map(u -> new Row(u.getId(), u.getUsername(), u.getFullName(), u.isActive()))
                .toList());
    }

    @POST
    @Path("/{id}/estado")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    public Response change(@PathParam("id") Long id, @FormParam("activo") String activo) {
        users.setCashierActive(id, "true".equals(activo));
        return Response.seeOther(URI.create("/cajeros")).build();
    }
}
