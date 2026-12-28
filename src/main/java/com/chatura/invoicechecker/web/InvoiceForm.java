package com.chatura.invoicechecker.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import com.chatura.invoicechecker.UserMessageException;
import com.chatura.invoicechecker.checks.Money;
import com.chatura.invoicechecker.model.Invoice;
import com.chatura.invoicechecker.model.LineItem;

/** The boxes on the review page. Everything is text here and is converted in applyTo(). */
public class InvoiceForm {

    private static final int SPARE_ROWS = 2;

    private long version;
    private String vendorName = "", invoiceNumber = "", invoiceDate = "", dueDate = "", currency = "";
    private String subtotal = "", tax = "", total = "";
    private List<Line> lines = new ArrayList<>();

    public static class Line {
        private String description = "", quantity = "", unitPrice = "", amount = "";

        boolean isEmpty() { return (description + quantity + unitPrice + amount).isBlank(); }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getQuantity() { return quantity; }
        public void setQuantity(String quantity) { this.quantity = quantity; }
        public String getUnitPrice() { return unitPrice; }
        public void setUnitPrice(String unitPrice) { this.unitPrice = unitPrice; }
        public String getAmount() { return amount; }
        public void setAmount(String amount) { this.amount = amount; }
    }

    public static InvoiceForm from(Invoice invoice) {
        InvoiceForm form = new InvoiceForm();
        form.version = invoice.getVersion();
        form.vendorName = text(invoice.getVendorName());
        form.invoiceNumber = text(invoice.getInvoiceNumber());
        form.invoiceDate = text(invoice.getInvoiceDate());
        form.dueDate = text(invoice.getDueDate());
        form.currency = text(invoice.getCurrency());
        form.subtotal = Money.show(invoice.getSubtotal());
        form.tax = Money.show(invoice.getTax());
        form.total = Money.show(invoice.getTotal());
        for (LineItem item : invoice.getLines()) {
            Line line = new Line();
            line.description = text(item.getDescription());
            line.quantity = Money.show(item.getQuantity());
            line.unitPrice = Money.show(item.getUnitPrice());
            line.amount = Money.show(item.getAmount());
            form.lines.add(line);
        }
        if (invoice.isPending()) {
            for (int i = 0; i < SPARE_ROWS; i++) form.lines.add(new Line());
        }
        return form;
    }

    public void applyTo(Invoice invoice) {
        List<LineItem> items = new ArrayList<>();
        for (Line line : lines) {
            if (line.isEmpty()) continue;
            items.add(new LineItem(emptyToNull(line.description), amount(line.quantity),
                    amount(line.unitPrice), amount(line.amount)));
        }
        LocalDate newInvoiceDate = date(invoiceDate);
        LocalDate newDueDate = date(dueDate);
        BigDecimal newSubtotal = amount(subtotal);
        BigDecimal newTax = amount(tax);
        BigDecimal newTotal = amount(total);
        // Nothing above changed the invoice, so a typing mistake can't leave it half updated.
        invoice.setVendorName(emptyToNull(vendorName));
        invoice.setInvoiceNumber(emptyToNull(invoiceNumber));
        invoice.setInvoiceDate(newInvoiceDate);
        invoice.setDueDate(newDueDate);
        invoice.setCurrency(emptyToNull(currency));
        invoice.setSubtotal(newSubtotal);
        invoice.setTax(newTax);
        invoice.setTotal(newTotal);
        invoice.getLines().clear();
        invoice.getLines().addAll(items);
    }

    private static BigDecimal amount(String text) {
        if (text == null || text.isBlank()) return null;
        BigDecimal value = Money.parse(text);
        if (value == null) throw new UserMessageException("\"" + text + "\" is not a number. Use a style like 1250.50. Nothing was saved");
        return value;
    }

    private static LocalDate date(String text) {
        if (text == null || text.isBlank()) return null;
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new UserMessageException("\"" + text + "\" is not a valid date. Nothing was saved");
        }
    }

    private static String text(Object value) { return value == null ? "" : value.toString(); }
    private static String emptyToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    public long getVersion() { return version; }
    public void setVersion(long version) { this.version = version; }
    public String getVendorName() { return vendorName; }
    public void setVendorName(String vendorName) { this.vendorName = vendorName; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }
    public String getInvoiceDate() { return invoiceDate; }
    public void setInvoiceDate(String invoiceDate) { this.invoiceDate = invoiceDate; }
    public String getDueDate() { return dueDate; }
    public void setDueDate(String dueDate) { this.dueDate = dueDate; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getSubtotal() { return subtotal; }
    public void setSubtotal(String subtotal) { this.subtotal = subtotal; }
    public String getTax() { return tax; }
    public void setTax(String tax) { this.tax = tax; }
    public String getTotal() { return total; }
    public void setTotal(String total) { this.total = total; }
    public List<Line> getLines() { return lines; }
    public void setLines(List<Line> lines) { this.lines = lines; }
}
