package com.chatura.invoicechecker.extraction;

import java.util.List;

/**
 * The AI's answer. Amounts are text, exactly as printed: turning them into
 * numbers is done by our own code (Money), where it can be tested.
 */
public record ExtractedInvoice(
        Integer documentCount,
        String vendorName,
        String invoiceNumber,
        String invoiceDateText,
        String invoiceDate,
        String dueDate,
        String currency,
        String subtotal,
        String tax,
        String total,
        List<Line> lines,
        List<String> unclearFields) {

    public record Line(String description, String quantity, String unitPrice, String amount) { }
}
