package com.facturadian.infrastructure.adapter.out.persistence.entity;

import com.facturadian.domain.model.InvoiceStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "invoices")
public class InvoiceEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "invoice_number", nullable = false, unique = true, length = 20)
    private String invoiceNumber;

    @Column(name = "issue_date", nullable = false)
    private LocalDate issueDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvoiceStatus status;

    @ManyToOne(optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private ClientEntity client;

    @ManyToOne
    @JoinColumn(name = "issued_by_id")
    private UserEntity issuedBy;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<InvoiceItemEntity> items = new ArrayList<>();

    @Column(precision = 14, scale = 2)
    private BigDecimal subtotal;

    @Column(precision = 14, scale = 2)
    private BigDecimal iva;

    @Column(name = "rete_iva", precision = 14, scale = 2)
    private BigDecimal reteIva;

    @Column(precision = 14, scale = 2)
    private BigDecimal total; @Column(name = "payment_method", length = 20) private String paymentMethod; @Column(name = "amount_received", precision = 14, scale = 2) private BigDecimal amountReceived; @Column(name = "paid_date") private LocalDate paidDate; @Column(name = "status_by", length = 20) private String statusBy; @Column(name = "status_at") private java.time.LocalDateTime statusAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }
    public LocalDate getIssueDate() { return issueDate; }
    public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }
    public InvoiceStatus getStatus() { return status; }
    public void setStatus(InvoiceStatus status) { this.status = status; }
    public ClientEntity getClient() { return client; }
    public UserEntity getIssuedBy() { return issuedBy; }
    public void setIssuedBy(UserEntity issuedBy) { this.issuedBy = issuedBy; }
    public void setClient(ClientEntity client) { this.client = client; }
    public List<InvoiceItemEntity> getItems() { return items; }
    public void setItems(List<InvoiceItemEntity> items) { this.items = items; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    public BigDecimal getIva() { return iva; }
    public void setIva(BigDecimal iva) { this.iva = iva; }
    public BigDecimal getReteIva() { return reteIva; }
    public void setReteIva(BigDecimal reteIva) { this.reteIva = reteIva; }
    public BigDecimal getTotal() { return total; } public String getStatusBy() { return statusBy; } public void setStatusBy(String v) { this.statusBy = v; } public java.time.LocalDateTime getStatusAt() { return statusAt; } public void setStatusAt(java.time.LocalDateTime v) { this.statusAt = v; } public LocalDate getPaidDate() { return paidDate; } public void setPaidDate(LocalDate v) { this.paidDate = v; } public String getPaymentMethod() { return paymentMethod; } public void setPaymentMethod(String m) { this.paymentMethod = m; } public BigDecimal getAmountReceived() { return amountReceived; } public void setAmountReceived(BigDecimal v) { this.amountReceived = v; }
    public void setTotal(BigDecimal total) { this.total = total; }
}