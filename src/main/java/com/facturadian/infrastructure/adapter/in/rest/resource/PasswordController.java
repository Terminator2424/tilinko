package com.facturadian.infrastructure.adapter.in.rest.resource;

import com.facturadian.application.port.in.UserUseCase;
import com.facturadian.domain.exception.BusinessException;
import io.quarkus.qute.Location;
import io.quarkus.qute.Template;
import io.quarkus.qute.TemplateInstance;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/mi-clave")
public class PasswordController {

    @Inject
    UserUseCase users;

    @Inject
    SecurityIdentity identity;

    @Inject
    @Location("account/password")
    Template view;

    @GET
    @Produces(MediaType.TEXT_HTML)
    public TemplateInstance page() {
        return view.instance();
    }

    @POST
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.TEXT_HTML)
    public TemplateInstance change(@FormParam("current") String current,
                                   @FormParam("password") String password,
                                   @FormParam("confirm") String confirm) {
        try {
            users.changeOwnPassword(identity.getPrincipal().getName(), current, password, confirm);
            return view.data("success", "Tu clave fue cambiada.");
        } catch (BusinessException e) {
            return view.data("error", e.getMessage());
        }
    }
}
