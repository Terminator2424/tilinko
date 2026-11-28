package com.facturadian.infrastructure.adapter.in.rest.resource;

import com.facturadian.application.port.in.InvoiceUseCase;
import com.facturadian.domain.model.Invoice;
import com.facturadian.domain.model.InvoiceStatus;
import io.quarkus.qute.Location;
import io.quarkus.qute.Template;
import io.quarkus.qute.TemplateData;
import io.quarkus.qute.TemplateInstance;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

@Path("/cuadre")
public class CashCloseController {

    @TemplateData
    public record Line(String method, long count, BigDecimal total) {}

    @Inject
    InvoiceUseCase invoices;

    @Inject
    SecurityIdentity identity;

    @Inject
    @Location("cash/close")
    Template close;

    @GET
    @Produces(MediaType.TEXT_HTML)
    public TemplateInstance page(@QueryParam("fecha") String fecha) {
        LocalDate day = LocalDate.now();
        try {
            if (fecha != null && !fecha.isBlank()) {
                day = LocalDate.parse(fecha);
            }
        } catch (DateTimeParseException e) {
            day = LocalDate.now();
        }
        LocalDate selected = day;
        boolean admin = identity.hasRole("admin");
        String user = identity.getPrincipal().getName();
        List<Invoice> paid = invoices.listInvoices(InvoiceStatus.PAID).stream()
                .filter(i -> selected.equals(i.getPaidDate()))
                .filter(i -> admin || (i.getIssuedBy() != null && user.equals(i.getIssuedBy().getUsername())))
                .toList();
        List<Line> lines = List.of("EFECTIVO", "NEQUI", "TARJETA", "TRANSFERENCIA").stream()
                .map(m -> new Line(m, paid.stream().filter(i -> m.equals(i.getPaymentMethod())).count(),
                        sum(paid.stream().filter(i -> m.equals(i.getPaymentMethod())).toList())))
                .toList();
        return close.data("lines", lines)
                .data("date", selected.toString())
                .data("total", sum(paid))
                .data("cash", lines.get(0).total())
                .data("admin", admin);
    }

    private static BigDecimal sum(List<Invoice> list) {
        return list.stream().map(Invoice::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
