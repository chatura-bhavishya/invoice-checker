package com.chatura.invoicechecker.checks;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.chatura.invoicechecker.InvoiceRepository;
import com.chatura.invoicechecker.model.Decision;
import com.chatura.invoicechecker.model.Invoice;

/** Looks for the same invoice among everything uploaded before, except rejected ones. */
@Service
public class DuplicateService {

    private final InvoiceRepository invoices;

    public DuplicateService(InvoiceRepository invoices) {
        this.invoices = invoices;
    }

    public List<DuplicateMatch> find(Invoice invoice) {
        long ownId = invoice.getId() == null ? -1 : invoice.getId();
        List<Invoice> candidates = invoices.findSimilar(ownId, Decision.REJECTED, invoice.getFileHash(),
                invoice.getNumberKey(), invoice.getVendorKey(), invoice.getTotal());
        List<DuplicateMatch> matches = new ArrayList<>();
        for (Invoice other : candidates) {
            DuplicateMatch match = compare(invoice, other);
            if (match != null) matches.add(match);
        }
        return matches;
    }

    static DuplicateMatch compare(Invoice a, Invoice b) {
        boolean sameVendor = a.getVendorKey() != null && a.getVendorKey().equals(b.getVendorKey());
        boolean sameNumber = a.getNumberKey() != null && a.getNumberKey().equals(b.getNumberKey());
        boolean sameTotal = a.getTotal() != null && b.getTotal() != null && a.getTotal().compareTo(b.getTotal()) == 0;
        boolean sameFile = a.getFileHash() != null && a.getFileHash().equals(b.getFileHash());
        boolean datesAgree = a.getInvoiceDate() == null || b.getInvoiceDate() == null
                || a.getInvoiceDate().equals(b.getInvoiceDate());

        if (sameVendor && sameNumber) return new DuplicateMatch(b, true, "Same vendor and invoice number");
        if (sameFile) return new DuplicateMatch(b, true, "Exactly the same file");
        // Weaker signs: the AI may have misread the vendor or the number.
        if (sameNumber && sameTotal) return new DuplicateMatch(b, false, "Same invoice number and total, different vendor name");
        if (sameVendor && sameTotal && datesAgree) {
            return new DuplicateMatch(b, false, "Same vendor, total and date, different invoice number");
        }
        return null;
    }
}
