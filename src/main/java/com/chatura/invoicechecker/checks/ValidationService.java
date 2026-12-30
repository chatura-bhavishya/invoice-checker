package com.chatura.invoicechecker.checks;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.chatura.invoicechecker.model.Invoice;
import com.chatura.invoicechecker.model.LineItem;

/**
 * Checks an invoice with ordinary code. It never asks the AI "are you sure?",
 * because an AI can be confident and wrong. Arithmetic can't be.
 */
@Service
public class ValidationService {

    /** Allows for one paisa of rounding. */
    private static final BigDecimal TOLERANCE = new BigDecimal("0.01");

    private final Clock clock;
    private final BigDecimal highValueLimit;

    public ValidationService(Clock clock, @Value("${app.checks.high-value-limit}") BigDecimal highValueLimit) {
        this.clock = clock;
        this.highValueLimit = highValueLimit;
    }

    public List<Check> check(Invoice invoice) {
        List<Check> checks = new ArrayList<>();
        checkReading(invoice, checks);
        checkRequiredFields(invoice, checks);
        checkLines(invoice, checks);
        checkTotals(invoice, checks);
        checkDates(invoice, checks);
        return checks;
    }

    private void checkReading(Invoice invoice, List<Check> checks) {
        Integer count = invoice.getDocumentCount();
        if (count != null && count == 0) checks.add(Check.problem("This file may not be an invoice"));
        if (count != null && count > 1) {
            checks.add(Check.problem("The file seems to contain " + count + " invoices. Split it and upload each one"));
        }
        invoice.getReadingProblems().lines().forEach(problem -> checks.add(Check.problem(problem)));
    }

    private void checkRequiredFields(Invoice invoice, List<Check> checks) {
        List<String> missing = new ArrayList<>();
        if (isBlank(invoice.getVendorName())) missing.add("vendor");
        if (isBlank(invoice.getInvoiceNumber())) missing.add("invoice number");
        if (invoice.getInvoiceDate() == null) missing.add("invoice date");
        if (isBlank(invoice.getCurrency())) missing.add("currency");
        if (invoice.getTotal() == null) missing.add("total");
        if (invoice.getLines().isEmpty()) missing.add("line items");
        checks.add(missing.isEmpty()
                ? Check.ok("All required fields are present")
                : Check.problem("Missing: " + String.join(", ", missing)));
    }

    private void checkLines(Invoice invoice, List<Check> checks) {
        boolean allGood = true;
        int number = 0;
        for (LineItem line : invoice.getLines()) {
            number++;
            if (line.getQuantity() == null || line.getUnitPrice() == null || line.getAmount() == null) {
                checks.add(Check.problem("Line " + number + ": quantity, price or amount is missing, so it can't be checked"));
                allGood = false;
                continue;
            }
            BigDecimal expected = line.getQuantity().multiply(line.getUnitPrice());
            if (!same(expected, line.getAmount())) {
                checks.add(Check.problem("Line " + number + ": " + Money.show(line.getQuantity()) + " × "
                        + Money.show(line.getUnitPrice()) + " = " + Money.show(expected)
                        + ", but the invoice says " + Money.show(line.getAmount())));
                allGood = false;
            }
        }
        if (allGood && number > 0) checks.add(Check.ok("Quantity × price is right on every line"));
    }

    private void checkTotals(Invoice invoice, List<Check> checks) {
        BigDecimal total = invoice.getTotal();
        BigDecimal linesSum = sumOfLines(invoice);
        BigDecimal subtotal = invoice.getSubtotal();

        if (linesSum != null && subtotal != null) {
            checks.add(same(linesSum, subtotal)
                    ? Check.ok("The lines add up to the subtotal")
                    : Check.problem("The lines add up to " + Money.show(linesSum) + ", but the subtotal says " + Money.show(subtotal)));
        }
        if (total == null) return; // already reported as missing

        BigDecimal beforeTax = subtotal != null ? subtotal : linesSum;
        if (beforeTax == null) {
            checks.add(Check.problem("The total can't be checked because amounts are missing"));
        } else {
            BigDecimal tax = invoice.getTax() == null ? BigDecimal.ZERO : invoice.getTax();
            BigDecimal expected = beforeTax.add(tax);
            checks.add(same(expected, total)
                    ? Check.ok("Amount before tax + tax = total")
                    : Check.problem(Money.show(beforeTax) + " + tax " + Money.show(tax) + " = " + Money.show(expected)
                            + ", but the total says " + Money.show(total)));
        }
        if (total.signum() <= 0) checks.add(Check.problem("The total is zero or negative. Is this a credit note?"));
        if (total.compareTo(highValueLimit) > 0) {
            checks.add(Check.problem("High value: above " + Money.show(highValueLimit) + ", so it always needs a look"));
        }
    }

    private void checkDates(Invoice invoice, List<Check> checks) {
        LocalDate date = invoice.getInvoiceDate();
        if (date == null) return; // already reported as missing
        LocalDate today = LocalDate.now(clock);
        int before = checks.size();

        if (date.isAfter(today.plusDays(1))) checks.add(Check.problem("The invoice date is in the future"));
        if (date.isBefore(today.minusYears(1))) checks.add(Check.problem("The invoice is more than a year old"));
        if (invoice.getDueDate() != null && invoice.getDueDate().isBefore(date)) {
            checks.add(Check.problem("The due date is before the invoice date"));
        }
        if (!"INR".equals(invoice.getCurrency()) && isUnclearDate(invoice.getInvoiceDateText())){ 
            checks.add(Check.problem("The date is printed as " + invoice.getInvoiceDateText()
                    + ". It was read as day/month, but it could be month/day"));
        }
        if (checks.size() == before) checks.add(Check.ok("The dates make sense"));
    }

    /** 03/04/2026 can mean 3 April or 4 March. 25/04/2026 and 04/04/2026 can only mean one day. */
    static boolean isUnclearDate(String text) {
        if (text == null) return false;
        String[] parts = text.trim().split("[/.\\-]");
        if (parts.length != 3 || !parts[0].matches("\\d{1,2}") || !parts[1].matches("\\d{1,2}")) return false;
        int first = Integer.parseInt(parts[0]);
        int second = Integer.parseInt(parts[1]);
        return first <= 12 && second <= 12 && first != second;
    }

    /** Null if any line has no amount, because then the sum would be wrong. */
    private static BigDecimal sumOfLines(Invoice invoice) {
        if (invoice.getLines().isEmpty()) return null;
        BigDecimal sum = BigDecimal.ZERO;
        for (LineItem line : invoice.getLines()) {
            if (line.getAmount() == null) return null;
            sum = sum.add(line.getAmount());
        }
        return sum;
    }

    /** compareTo, not equals: for BigDecimal, 2.0 equals 2.00 is false. */
    private static boolean same(BigDecimal a, BigDecimal b) {
        return a.subtract(b).abs().compareTo(TOLERANCE) <= 0;
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
