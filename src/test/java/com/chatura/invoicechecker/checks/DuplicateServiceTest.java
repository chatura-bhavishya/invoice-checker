package com.chatura.invoicechecker.checks;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.chatura.invoicechecker.model.Invoice;

class DuplicateServiceTest {

    private static Invoice invoice(String vendor, String number, String total, int day) {
        Invoice i = new Invoice();
        i.setVendorName(vendor);
        i.setInvoiceNumber(number);
        i.setTotal(new BigDecimal(total));
        i.setInvoiceDate(LocalDate.of(2026, 11, day));
        return i;
    }

    private final Invoice first = invoice("Sri Lakshmi Traders Pvt. Ltd.", "SLT-0142", "6495.90", 20);

    @Test
    void sameInvoiceWrittenDifferentlyIsCertain() {
        assertTrue(DuplicateService.compare(first, invoice("SRI LAKSHMI TRADERS PRIVATE LIMITED", "slt 0142", "6495.90", 20)).certain());
    }

    @Test
    void sameFileIsCertainEvenIfNothingWasRead() {
        Invoice a = new Invoice();
        Invoice b = new Invoice();
        a.setFileHash("abc");
        b.setFileHash("abc");
        assertTrue(DuplicateService.compare(a, b).certain());
    }

    @Test
    void misreadNumberIsOnlyAWarning() {
        assertFalse(DuplicateService.compare(first, invoice("Sri Lakshmi Traders", "SLT-0I42", "6495.90", 20)).certain());
    }

    @Test
    void monthlyBillsAreNotDuplicates() {
        assertNull(DuplicateService.compare(first, invoice("Sri Lakshmi Traders", "SLT-0150", "6495.90", 27)));
    }

    @Test
    void sameNumberFromAnotherVendorIsFine() {
        assertNull(DuplicateService.compare(first, invoice("Deccan Stationers", "SLT-0142", "100", 20)));
    }

    @Test
    void emptyInvoicesDoNotMatchEachOther() {
        assertNull(DuplicateService.compare(new Invoice(), new Invoice()));
    }
}
