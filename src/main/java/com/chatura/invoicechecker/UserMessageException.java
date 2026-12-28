package com.chatura.invoicechecker;

/** A problem the clerk can understand and fix. The message is shown on the page. */
public class UserMessageException extends RuntimeException {
    public UserMessageException(String message) {
        super(message);
    }
}
