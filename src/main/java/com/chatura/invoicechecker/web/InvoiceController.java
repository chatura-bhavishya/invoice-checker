package com.chatura.invoicechecker.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.chatura.invoicechecker.InvoiceService;
import com.chatura.invoicechecker.UserMessageException;
import com.chatura.invoicechecker.checks.Money;
import com.chatura.invoicechecker.model.Invoice;
import com.chatura.invoicechecker.model.StoredFile;

import jakarta.servlet.http.HttpServletResponse;

/** Connects web pages to InvoiceService. It holds no business rules. */
@Controller
public class InvoiceController {

    private final InvoiceService service;

    public InvoiceController(InvoiceService service) {
        this.service = service;
    }

    @GetMapping("/")
    public String list(Model model, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        model.addAttribute("rows", service.list());
        return "list";
    }

    @PostMapping("/invoices")
    public String upload(@RequestParam("file") MultipartFile file, RedirectAttributes flash) throws IOException {
        try {
            return "redirect:/invoices/" + service.upload(file.getOriginalFilename(), file.getBytes());
        } catch (UserMessageException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/";
        }
    }

    @GetMapping("/invoices/{id}")
    public String review(@PathVariable("id") Long id, Model model, RedirectAttributes flash) {
        try {
            Invoice invoice = service.get(id);
            model.addAttribute("invoice", invoice);
            model.addAttribute("form", InvoiceForm.from(invoice));
            model.addAttribute("assessment", service.assess(invoice));
            model.addAttribute("isPdf", "application/pdf".equals(service.getFile(id).getContentType()));
            return "review";
        } catch (UserMessageException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/";
        }
    }

    @GetMapping("/invoices/{id}/file")
    public ResponseEntity<byte[]> file(@PathVariable("id") Long id) {
        StoredFile file = service.getFile(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.getContentType()))
                .header("X-Content-Type-Options", "nosniff")
                .body(file.getBytes());
    }

    @PostMapping("/invoices/{id}/read-again")
    public String readAgain(@PathVariable("id") Long id, @RequestParam("version") long version, RedirectAttributes flash) {
        return run(id, flash, null, () -> service.readAgain(id, version));
    }

    @PostMapping("/invoices/{id}/save")
    public String save(@PathVariable("id") Long id, @ModelAttribute("form") InvoiceForm form, RedirectAttributes flash) {
        return run(id, flash, "Saved. The checks were run again", () -> service.saveCorrections(id, form));
    }

    @PostMapping("/invoices/{id}/approve")
    public String approve(@PathVariable("id") Long id, @RequestParam("version") long version,
                          @RequestParam("clerk") String clerk, @RequestParam("note") String note, RedirectAttributes flash) {
        return run(id, flash, "Approved", () -> service.approve(id, version, clerk, note));
    }

    @PostMapping("/invoices/{id}/reject")
    public String reject(@PathVariable("id") Long id, @RequestParam("version") long version,
                         @RequestParam("clerk") String clerk, @RequestParam("note") String note, RedirectAttributes flash) {
        return run(id, flash, "Rejected", () -> service.reject(id, version, clerk, note));
    }

    /** Approved invoices for the payment system, so nobody has to type them again. */
    @GetMapping("/approved.csv")
    public ResponseEntity<byte[]> approvedCsv() {
        StringBuilder csv = new StringBuilder("id,vendor,invoice_number,invoice_date,due_date,currency,subtotal,tax,total,approved_by,approved_at\n");
        for (Invoice i : service.approved()) {
            csv.append(i.getId()).append(',').append(cell(i.getVendorName())).append(',').append(cell(i.getInvoiceNumber()))
                    .append(',').append(cell(i.getInvoiceDate())).append(',').append(cell(i.getDueDate()))
                    .append(',').append(cell(i.getCurrency())).append(',').append(Money.show(i.getSubtotal()))
                    .append(',').append(Money.show(i.getTax())).append(',').append(Money.show(i.getTotal()))
                    .append(',').append(cell(i.getDecidedBy())).append(',').append(cell(i.getDecidedAt())).append('\n');
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=approved-invoices.csv")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String tooBig(RedirectAttributes flash) {
        flash.addFlashAttribute("error", "The file is too big. The limit is 10 MB");
        return "redirect:/";
    }

    /** Runs an action, then goes back to the review page with a message. */
    private String run(Long id, RedirectAttributes flash, String success, Runnable action) {
        try {
            action.run();
            flash.addFlashAttribute("success", success);
        } catch (UserMessageException e) {
            flash.addFlashAttribute("error", e.getMessage());
        } catch (OptimisticLockingFailureException e) {
            flash.addFlashAttribute("error", "Someone else changed this invoice. Check the new values and try again");
        }
        return "redirect:/invoices/" + id;
    }

    /** Quotes the text, and stops a cell starting with = + - @ from running as a spreadsheet formula. */
    static String cell(Object value) {
        if (value == null) return "";
        String s = value.toString().replace("\"", "\"\"");
        if (s.matches("(?s)[=+\\-@\\t\\r].*")) s = "'" + s;
        return "\"" + s + "\"";
    }
}
