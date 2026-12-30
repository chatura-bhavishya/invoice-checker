package com.chatura.invoicechecker;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.HexFormat;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.chatura.invoicechecker.checks.Assessment;
import com.chatura.invoicechecker.checks.DuplicateMatch;
import com.chatura.invoicechecker.checks.DuplicateService;
import com.chatura.invoicechecker.checks.Money;
import com.chatura.invoicechecker.checks.PhotoQuality;
import com.chatura.invoicechecker.checks.Status;
import com.chatura.invoicechecker.checks.ValidationService;
import com.chatura.invoicechecker.extraction.ExtractedInvoice;
import com.chatura.invoicechecker.extraction.ExtractionException;
import com.chatura.invoicechecker.extraction.ExtractionService;
import com.chatura.invoicechecker.model.Decision;
import com.chatura.invoicechecker.model.Invoice;
import com.chatura.invoicechecker.model.LineItem;
import com.chatura.invoicechecker.model.StoredFile;
import com.chatura.invoicechecker.web.InvoiceForm;

/** The main workflow: upload -> AI reads -> code checks -> clerk decides. */
@Service
public class InvoiceService {

    private final InvoiceRepository invoices;
    private final StoredFileRepository files;
    private final ExtractionService extraction;
    private final ValidationService validation;
    private final DuplicateService duplicates;
    private final Clock clock;

    public InvoiceService(InvoiceRepository invoices, StoredFileRepository files, ExtractionService extraction,
                          ValidationService validation, DuplicateService duplicates, Clock clock) {
        this.invoices = invoices;
        this.files = files;
        this.extraction = extraction;
        this.validation = validation;
        this.duplicates = duplicates;
        this.clock = clock;
    }

    /** One row of the list page. */
    public record Row(Invoice invoice, Status status) { }

    /** Not @Transactional on purpose: the AI call is slow and shouldn't hold a database connection. */
    public Long upload(String fileName, byte[] bytes) {
        String contentType = detectType(bytes);
        Invoice invoice = new Invoice();
        invoice.setFileName(shorten(fileName, 200));
        invoice.setFileHash(sha256(bytes));
        invoice.setUploadedAt(LocalDateTime.now(clock));
        for (Invoice old : invoices.findByFileHashOrderByIdAsc(invoice.getFileHash())) {
            if (old.getDecision() != Decision.REJECTED) {
                throw new UserMessageException("This exact file is already uploaded as invoice #" + old.getId());
            }
        }
        try {
            String answer = extraction.read(bytes, contentType);
            invoice.setAiAnswer(answer);
            fill(invoice, extraction.parse(answer));
        } catch (ExtractionException e) {
            // Still save it, so the clerk can type the fields and nothing gets lost.
            invoice.addReadingProblem(e.getMessage());
        }
        if (!contentType.equals("application/pdf") && PhotoQuality.isBlurry(bytes)) {
            invoice.addReadingProblem("This photo looks blurry, so some values may be wrong. Upload a clearer photo, or compare every field with the original");
        }
        invoice.setFileId(files.save(new StoredFile(contentType, bytes)).getId());
        return invoices.save(invoice).getId();
    }

    public void readAgain(Long id, long version) {
        Invoice invoice = getPending(id, version);
        if (invoice.getDocumentCount() != null) throw new UserMessageException("The AI has already read this invoice");
        StoredFile file = getFile(id);
        try {
            String answer = extraction.read(file.getBytes(), file.getContentType());
            ExtractedInvoice read = extraction.parse(answer);
            invoice.clearReadingProblems();
            invoice.getLines().clear();
            invoice.setAiAnswer(answer);
            fill(invoice, read);
        } catch (ExtractionException e) {
            throw new UserMessageException("Still not read. " + e.getMessage());
        }
        if (!file.getContentType().equals("application/pdf") && PhotoQuality.isBlurry(file.getBytes())) {
            invoice.addReadingProblem("This photo looks blurry, so some values may be wrong. Upload a clearer photo, or compare every field with the original");
        }
        invoices.save(invoice);
    }

    @Transactional(readOnly = true)
    public List<Row> list() {
        // Checked fresh each time, because a later upload can turn an earlier invoice into a duplicate.
        return invoices.findAllByOrderByIdDesc().stream()
                .map(i -> new Row(i, i.isPending() ? assess(i).status() : null)).toList();
    }

    public Invoice get(Long id) {
        return invoices.findById(id).orElseThrow(() -> new UserMessageException("Invoice not found"));
    }

    public StoredFile getFile(Long id) {
        return files.findById(get(id).getFileId()).orElseThrow(() -> new UserMessageException("File not found"));
    }

    public List<Invoice> approved() {
        return invoices.findByDecisionOrderByIdAsc(Decision.APPROVED);
    }

    public Assessment assess(Invoice invoice) {
        return new Assessment(validation.check(invoice), duplicates.find(invoice));
    }

    @Transactional
    public void saveCorrections(Long id, InvoiceForm form) {
        Invoice invoice = getPending(id, form.getVersion());
        form.applyTo(invoice);
        invoices.save(invoice);
    }

    @Transactional
    public void approve(Long id, long version, String clerk, String note) {
        requireName(clerk);
        Invoice invoice = getPending(id, version);
        if (invoice.getVendorKey() == null || invoice.getNumberKey() == null || invoice.getTotal() == null) {
            throw new UserMessageException("Vendor, invoice number and total are needed before approving");
        }
        // Checked again now, not only at upload: another clerk may have approved a copy since then.
        Assessment assessment = assess(invoice);
        for (DuplicateMatch match : assessment.duplicates()) {
            if (match.certain() && match.other().getDecision() == Decision.APPROVED) {
                throw new UserMessageException("Not approved: invoice #" + match.other().getId()
                        + " is already approved. " + match.reason());
            }
        }
        if (assessment.status() != Status.CHECKS_PASSED && isBlank(note)) {
            throw new UserMessageException("This invoice has warnings. Write a note saying what you checked, then approve");
        }
        invoice.decide(Decision.APPROVED, clerk.trim(), shorten(note, 1000), LocalDateTime.now(clock));
        try {
            invoices.saveAndFlush(invoice);
        } catch (DataIntegrityViolationException e) {
            // Two clerks clicked at the same moment. The unique approvedKey lets only the first one through.
            throw new UserMessageException("Not approved: someone has just approved the same invoice");
        }
    }

    @Transactional
    public void reject(Long id, long version, String clerk, String note) {
        requireName(clerk);
        if (isBlank(note)) throw new UserMessageException("Write a note saying why it is rejected");
        Invoice invoice = getPending(id, version);
        invoice.decide(Decision.REJECTED, clerk.trim(), shorten(note, 1000), LocalDateTime.now(clock));
        invoices.save(invoice);
    }

    private Invoice getPending(Long id, long version) {
        Invoice invoice = get(id);
        if (!invoice.isPending()) throw new UserMessageException("This invoice has already been decided");
        if (invoice.getVersion() != version) {
            throw new UserMessageException("Someone else changed this invoice. Check the new values and try again");
        }
        return invoice;
    }

    /** Copies the AI's text into real types. Anything that can't be converted safely becomes a warning. */
    private void fill(Invoice invoice, ExtractedInvoice read) {
        invoice.setDocumentCount(read.documentCount());
        invoice.setVendorName(shorten(blankToNull(read.vendorName()), 200));
        invoice.setInvoiceNumber(shorten(blankToNull(read.invoiceNumber()), 100));
        invoice.setInvoiceDateText(shorten(blankToNull(read.invoiceDateText()), 100));
        invoice.setCurrency(shorten(blankToNull(read.currency()), 10));
        invoice.setInvoiceDate(date(invoice, "invoice date", read.invoiceDate()));
        invoice.setDueDate(date(invoice, "due date", read.dueDate()));
        invoice.setSubtotal(number(invoice, "subtotal", read.subtotal(), false));
        invoice.setTax(number(invoice, "tax", read.tax(), false));
        invoice.setTotal(number(invoice, "total", read.total(), false));
        if (read.lines() != null) {
            int n = 0;
            for (ExtractedInvoice.Line line : read.lines()) {
                n++;
                invoice.getLines().add(new LineItem(shorten(line.description(), 1000),
                        number(invoice, "line " + n + " quantity", line.quantity(), true),
                        number(invoice, "line " + n + " price", line.unitPrice(), false),
                        number(invoice, "line " + n + " amount", line.amount(), false)));
            }
        }
        if (read.unclearFields() != null && !read.unclearFields().isEmpty()) {
            invoice.addReadingProblem("The AI found these hard to read: " + String.join(", ", read.unclearFields()));
        }
    }

    private static BigDecimal number(Invoice invoice, String name, String text, boolean quantity) {
        if (isBlank(text)) return null;
        BigDecimal value = quantity ? Money.parseQuantity(text) : Money.parse(text);
        if (value == null) invoice.addReadingProblem("The " + name + " reads \"" + text + "\", which can't be understood safely");
        return value;
    }

    private static LocalDate date(Invoice invoice, String name, String text) {
        if (isBlank(text)) return null;
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            invoice.addReadingProblem("The " + name + " reads \"" + text + "\", which isn't a valid date");
            return null;
        }
    }

    /** Looks at the first bytes of the file, because a file name can lie. */
    static String detectType(byte[] b) {
        if (b.length > 4 && b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F') return "application/pdf";
        if (b.length > 4 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return "image/png";
        if (b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return "image/jpeg";
        throw new UserMessageException("Please upload a PDF, PNG or JPG file");
    }

    /** The same file always gives the same fingerprint. */
    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // every Java version has SHA-256
        }
    }

    private static void requireName(String clerk) {
        if (isBlank(clerk)) throw new UserMessageException("Enter your name so there is a record of who decided");
        if (clerk.length() > 100) throw new UserMessageException("The name is too long");
    }

    private static boolean isBlank(String s) { return s == null || s.isBlank(); }
    private static String blankToNull(String s) { return isBlank(s) ? null : s.trim(); }
    private static String shorten(String s, int max) { return s == null || s.length() <= max ? s : s.substring(0, max); }
}
