package com.chatura.invoicechecker.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.chatura.invoicechecker.checks.Keys;

import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Version;

@Entity
public class Invoice {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** JPA raises this on every update, so two clerks can't silently overwrite each other. */
    @Version
    private long version;

    // ----- Fields read from the invoice (the clerk can correct them) -----
    private String vendorName;
    private String invoiceNumber;
    private LocalDate invoiceDate;
    private LocalDate dueDate;
    private String currency;
    @Column(precision = 14, scale = 2)
    private BigDecimal subtotal;
    @Column(precision = 14, scale = 2)
    private BigDecimal tax;
    @Column(precision = 14, scale = 2)
    private BigDecimal total;
    @ElementCollection
    @OrderColumn
    private List<LineItem> lines = new ArrayList<>();

    // ----- Simplified copies used to spot duplicates: "INV-0042" and "inv 0042" match -----
    private String vendorKey;
    private String numberKey;

    // ----- About the upload and the AI reading -----
    private String fileName;
    private String fileHash;
    private Long fileId;
    private LocalDateTime uploadedAt;
    /** The date exactly as printed, so an unclear one like 03/04/2026 can be flagged. */
    private String invoiceDateText;
    /** How many separate invoices the AI saw in the file. Null if the AI didn't read it. */
    private Integer documentCount;
    /** Things that could not be read safely, one per line. */
    @Column(length = 4000)
    private String readingProblems = "";
    /** What the AI first answered. Never changed, so corrections can be compared with it. */
    @Lob
    private String aiAnswer;

    // ----- The clerk's decision -----
    @Enumerated(EnumType.STRING)
    private Decision decision = Decision.PENDING;
    private String decidedBy;
    @Column(length = 1000)
    private String decisionNote;
    private LocalDateTime decidedAt;
    /**
     * Filled in only on approval. The database allows each value once, so the same
     * invoice can't be approved twice even if two clerks click at the same moment.
     */
    @Column(unique = true)
    private String approvedKey;

    public void setVendorName(String vendorName) {
        this.vendorName = vendorName;
        this.vendorKey = Keys.vendor(vendorName);
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
        this.numberKey = Keys.number(invoiceNumber);
    }

    public void addReadingProblem(String problem) {
        String all = readingProblems.isEmpty() ? problem : readingProblems + "\n" + problem;
        readingProblems = all.length() > 4000 ? all.substring(0, 4000) : all;
    }

    public void clearReadingProblems(){ 
        readingProblems = "";
    }

    public void decide(Decision decision, String by, String note, LocalDateTime at) {
        this.decision = decision;
        this.decidedBy = by;
        this.decisionNote = note;
        this.decidedAt = at;
        this.approvedKey = decision == Decision.APPROVED ? vendorKey + "|" + numberKey : null;
    }

    public boolean isPending() { return decision == Decision.PENDING; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public long getVersion() { return version; }
    public String getVendorName() { return vendorName; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public LocalDate getInvoiceDate() { return invoiceDate; }
    public void setInvoiceDate(LocalDate invoiceDate) { this.invoiceDate = invoiceDate; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    public BigDecimal getTax() { return tax; }
    public void setTax(BigDecimal tax) { this.tax = tax; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public List<LineItem> getLines() { return lines; }
    public String getVendorKey() { return vendorKey; }
    public String getNumberKey() { return numberKey; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFileHash() { return fileHash; }
    public void setFileHash(String fileHash) { this.fileHash = fileHash; }
    public Long getFileId() { return fileId; }
    public void setFileId(Long fileId) { this.fileId = fileId; }
    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }
    public String getInvoiceDateText() { return invoiceDateText; }
    public void setInvoiceDateText(String invoiceDateText) { this.invoiceDateText = invoiceDateText; }
    public Integer getDocumentCount() { return documentCount; }
    public void setDocumentCount(Integer documentCount) { this.documentCount = documentCount; }
    public String getReadingProblems() { return readingProblems; }
    public String getAiAnswer() { return aiAnswer; }
    public void setAiAnswer(String aiAnswer) { this.aiAnswer = aiAnswer; }
    public Decision getDecision() { return decision; }
    public String getDecidedBy() { return decidedBy; }
    public String getDecisionNote() { return decisionNote; }
    public LocalDateTime getDecidedAt() { return decidedAt; }
    public String getApprovedKey() { return approvedKey; }
}
