package com.facturadian.infrastructure.adapter.in.rest.resource;

import com.facturadian.application.port.in.PasswordResetUseCase;
import com.facturadian.application.port.in.UserUseCase;
import com.facturadian.domain.exception.BusinessException;
import com.facturadian.infrastructure.config.PublicUrlProvider;
import io.quarkus.logging.Log;
import io.quarkus.qute.Location;
import io.quarkus.qute.Template;
import io.quarkus.qute.TemplateInstance;
import io.vertx.core.http.HttpServerRequest;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.NewCookie;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/")
@Tag(name = "Autenticación", description = "Vistas HTML de inicio de sesión, registro, recuperación de contraseña y cierre de sesión")
public class AuthController {

    @Inject
    UserUseCase users;

    @Inject
    PasswordResetUseCase passwordReset;

    @Inject
    PublicUrlProvider publicUrl;

    @Inject
    @Location("auth/login")
    Template login;

    @Inject
    @Location("auth/register")
    Template register;

    @Inject
    @Location("auth/forgot")
    Template forgot;

    @Inject
    @Location("auth/reset")
    Template resetTemplate;

    @GET
    @Path("/login")
    @Produces(MediaType.TEXT_HTML)
    @Operation(summary = "Pantalla de inicio de sesión", description = "Se entra con el usuario o con el correo")
    public TemplateInstance loginPage(@QueryParam("error") String error,
                                      @QueryParam("registered") String registered,
                                      @QueryParam("reset") String resetDone) {
        return login.data("error", error != null)
                .data("registered", registered != null)
                .data("reset", resetDone != null);
    }

    @GET
    @Path("/registro")
    @jakarta.annotation.security.RolesAllowed("admin")
    @Produces(MediaType.TEXT_HTML)
    @Operation(summary = "Pantalla de registro")
    public TemplateInstance registerPage(@QueryParam("created") String created) {
        return register.data("created", created != null);
    }

    @POST
    @Path("/registro")
    @jakarta.annotation.security.RolesAllowed("admin")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.TEXT_HTML)
    @Operation(summary = "Registrar usuario")
    public Response doRegister(@FormParam("username") String username,
                               @FormParam("fullName") String fullName,
                               @FormParam("email") String email,
                               @FormParam("password") String password,
                               @FormParam("confirm") String confirm) {
        try {
            users.register(username, fullName, email, password, confirm);
            return Response.seeOther(URI.create("/registro?created=true")).build();
        } catch (BusinessException e) {
            String html = register.data("error", e.getMessage())
                    .data("username", username)
                    .data("fullName", fullName)
                    .data("email", email)
                    .render();
            return Response.status(Response.Status.BAD_REQUEST).type(MediaType.TEXT_HTML).entity(html).build();
        }
    }

    @GET
    @Path("/olvide")
    @Produces(MediaType.TEXT_HTML)
    @Operation(summary = "Pantalla para pedir el enlace de recuperación")
    public TemplateInstance forgotPage() {
        return forgot.instance();
    }

    @POST
    @Path("/olvide")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.TEXT_HTML)
    @Operation(summary = "Pedir enlace de recuperación",
            description = "Responde siempre lo mismo, exista o no el correo, para no revelar qué correos están registrados")
    public Response doForgot(@FormParam("email") String email, @Context HttpServerRequest request) {
        String client = request.remoteAddress() == null ? null : request.remoteAddress().hostAddress();
        try {
            passwordReset.requestReset(email, publicUrl.baseUrl(), client);
        } catch (RuntimeException e) {
            Log.warn("No se pudo procesar la solicitud de recuperación: " + e.getMessage());
        }
        String html = forgot.data("sent", true).render();
        return Response.ok(html, MediaType.TEXT_HTML).build();
    }

    @GET
    @Path("/restablecer")
    @Produces(MediaType.TEXT_HTML)
    @Operation(summary = "Pantalla para crear una contraseña nueva con el enlace del correo")
    public TemplateInstance resetPage(@QueryParam("token") String token) {
        return resetTemplate.data("token", token == null ? "" : token)
                .data("valid", passwordReset.isTokenValid(token));
    }

    @POST
    @Path("/restablecer")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.TEXT_HTML)
    @Operation(summary = "Guardar la contraseña nueva")
    public Response doReset(@FormParam("token") String token,
                            @FormParam("password") String password,
                            @FormParam("confirm") String confirm) {
        try {
            passwordReset.resetPassword(token, password, confirm);
            return Response.seeOther(URI.create("/login?reset=true")).build();
        } catch (BusinessException e) {
            String html = resetTemplate.data("token", token == null ? "" : token)
                    .data("valid", passwordReset.isTokenValid(token))
                    .data("error", e.getMessage())
                    .render();
            return Response.status(Response.Status.BAD_REQUEST).type(MediaType.TEXT_HTML).entity(html).build();
        }
    }

    @POST
    @Path("/salir")
    @Operation(summary = "Cerrar sesión")
    public Response logout() {
        NewCookie expired = new NewCookie.Builder("facturadian-session")
                .value("").path("/").maxAge(0).httpOnly(true).build();
        return Response.seeOther(URI.create("/login")).cookie(expired).build();
    }
}