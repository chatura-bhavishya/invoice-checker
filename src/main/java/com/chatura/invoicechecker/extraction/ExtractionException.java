package com.chatura.invoicechecker.extraction;

/** The AI could not read the invoice. The clerk can still type the fields by hand. */
public class ExtractionException extends RuntimeException {
    public ExtractionException(String message) {
        super(message);
    }
}
