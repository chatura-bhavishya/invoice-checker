package com.chatura.invoicechecker.checks;

/** The result of one check, worded for the clerk. */
public record Check(boolean passed, String message) {
    static Check ok(String message) { return new Check(true, message); }
    static Check problem(String message) { return new Check(false, message); }
}
