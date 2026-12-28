package com.chatura.invoicechecker.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** One row of an invoice. It has no id of its own: it only exists inside an Invoice. */
@Embeddable
public class LineItem {
    @Column(length = 1000)
    private String description;
    @Column(precision = 14, scale = 4)
    private BigDecimal quantity;
    @Column(precision = 14, scale = 4)
    private BigDecimal unitPrice;
    @Column(precision = 14, scale = 2)
    private BigDecimal amount;

    protected LineItem() { } // needed by JPA

    public LineItem(String description, BigDecimal quantity, BigDecimal unitPrice, BigDecimal amount) {
        this.description = description;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.amount = amount;
    }

    public String getDescription() { return description; }
    public BigDecimal getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getAmount() { return amount; }
}
