package com.chatura.invoicechecker.checks;

import java.util.Locale;

/** Simplifies names and numbers so that small differences in writing don't hide a duplicate. */
public final class Keys {
    private Keys() { }

    /** "INV-0042", "inv 0042" and "Inv/0042" all become "INV0042". */
    public static String number(String invoiceNumber) {
        if (invoiceNumber == null) return null;
        String key = invoiceNumber.toUpperCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
        return key.isEmpty() ? null : key;
    }

    /** "Sri Lakshmi Traders Pvt. Ltd." and "SRI LAKSHMI TRADERS PRIVATE LIMITED" both become "srilakshmitraders". */
    public static String vendor(String name) {
        if (name == null) return null;
        String key = name.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{M}\\p{N} ]", " ")
                .replaceAll("\\b(pvt|private|ltd|limited|llp|inc|plc|co|company)\\b", " ")
                .replaceAll("\\s+", "");
        return key.isEmpty() ? null : key;
    }
}
