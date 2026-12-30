package com.chatura.invoicechecker.checks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.chatura.invoicechecker.model.Invoice;
import com.chatura.invoicechecker.model.LineItem;

class ValidationServiceTest {

    private final Clock today = Clock.fixed(Instant.parse("2026-12-29T10:00:00Z"), ZoneOffset.UTC);
    private final ValidationService service = new ValidationService(today, new BigDecimal("100000"));

    static Invoice goodInvoice() {
        Invoice i = new Invoice();
        i.setVendorName("Sri Lakshmi Traders Pvt Ltd");
        i.setInvoiceNumber("SLT-0142");
        i.setInvoiceDate(LocalDate.of(2026, 11, 20));
        i.setDueDate(LocalDate.of(2026, 12, 20));
        i.setCurrency("INR");
        i.getLines().add(line("2", "1500", "3000"));
        i.getLines().add(line("10", "250.50", "2505"));
        i.setSubtotal(new BigDecimal("5505"));
        i.setTax(new BigDecimal("990.90"));
        i.setTotal(new BigDecimal("6495.90"));
        return i;
    }

    static LineItem line(String quantity, String price, String amount) {
        return new LineItem("Item", new BigDecimal(quantity), new BigDecimal(price), new BigDecimal(amount));
    }

    private List<String> problems(Invoice invoice) {
        return service.check(invoice).stream().filter(c -> !c.passed()).map(Check::message).toList();
    }

    @Test
    void goodInvoicePasses() {
        assertEquals(List.of(), problems(goodInvoice()));
    }

    @Test
    void wrongTotalIsCaught() {
        Invoice i = goodInvoice();
        i.setTotal(new BigDecimal("6945.90")); // two digits swapped, a common typing mistake
        assertEquals(1, problems(i).size());
        assertTrue(problems(i).get(0).contains("the total says 6945.90"));
    }

    @Test
    void wrongLineIsCaught() {
        Invoice i = goodInvoice();
        i.getLines().set(0, line("2", "1500", "8000"));
        assertEquals(2, problems(i).size()); // the line itself, and the sum of the lines
    }

    @Test
    void missingFieldsAreListed() {
        Invoice i = goodInvoice();
        i.setInvoiceNumber(null);
        i.setCurrency(" ");
        assertEquals(List.of("Missing: invoice number, currency"), problems(i));
    }

    @Test
    void emptyInvoiceDoesNotCrash() {
        assertFalse(problems(new Invoice()).isEmpty());
    }

    @Test
    void oddDatesAreCaught() {
        Invoice i = goodInvoice();
        i.setInvoiceDate(LocalDate.of(2027, 3, 1));
        assertEquals(2, problems(i).size()); // in the future, and after the due date
        i = goodInvoice();
        i.setInvoiceDateText("03/04/2026");
        assertEquals(0, problems(i).size()); // INR: read as day/month
        i.setCurrency("USD");
        assertEquals(1, problems(i).size());
    }

    @Test
    void onlyConfusingDatesAreUnclear() {
        assertTrue(ValidationService.isUnclearDate("03/04/2026"));
        assertFalse(ValidationService.isUnclearDate("25/04/2026"));
        assertFalse(ValidationService.isUnclearDate("04/04/2026"));
        assertFalse(ValidationService.isUnclearDate("3 April 2026"));
        assertFalse(ValidationService.isUnclearDate("2026-04-03"));
    }

    @Test
    void highValueAndSeveralInvoicesNeedALook() {
        Invoice i = goodInvoice();
        i.getLines().clear();
        i.getLines().add(line("1", "200000", "200000"));
        i.setSubtotal(null);
        i.setTax(null);
        i.setTotal(new BigDecimal("200000"));
        i.setDocumentCount(2);
        assertEquals(2, problems(i).size());
    }
}
