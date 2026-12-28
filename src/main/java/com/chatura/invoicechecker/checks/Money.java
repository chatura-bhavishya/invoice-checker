package com.chatura.invoicechecker.checks;

import java.math.BigDecimal;

/**
 * Turns printed amounts into BigDecimal. BigDecimal is exact; double is not
 * (0.1 + 0.2 gives 0.30000000000000004), so double must never be used for money.
 */
public final class Money {
    private Money() { }

    /**
     * Returns null when the text can't be read with certainty. For example "1.234,50" could
     * follow a different number style, so a person should decide instead of the program guessing.
     */
    public static BigDecimal parse(String text) {
        if (text == null) return null;
        String s = text.replaceAll("(?i)rs\\.?|inr|gbp|usd|eur|[₹$£€]", "").replaceAll("[\\s\\u00A0]", "");
        if (s.endsWith("/-")) s = s.substring(0, s.length() - 2); // Indian style: 500/-
        boolean plain = s.matches("-?\\d{1,10}(\\.\\d{1,4})?");
        boolean withCommas = s.matches("-?\\d{1,3}(,\\d{2,3}){0,3},\\d{3}(\\.\\d{1,4})?"); // 1,234.50 or 1,23,456.00
        return plain || withCommas ? new BigDecimal(s.replace(",", "")) : null;
    }

    /** Quantities may carry a unit, such as "3 pcs" or "10 hours". */
    public static BigDecimal parseQuantity(String text) {
        return text == null ? null : parse(text.trim().replaceAll("\\s*[A-Za-z]+\\.?$", ""));
    }

    /** For showing in a form: 2.0000 becomes 2, and 450.50 stays 450.50. */
    public static String show(BigDecimal value) {
        if (value == null) return "";
        BigDecimal v = value.stripTrailingZeros();
        if (v.scale() == 1) v = v.setScale(2);
        return (v.scale() < 0 ? v.setScale(0) : v).toPlainString();
    }
}
