package com.chatura.invoicechecker.checks;

/** What the checks say. This is advice for the clerk: nothing is approved automatically. */
public enum Status {
    CHECKS_PASSED("Checks passed"),
    NEEDS_LOOK("Needs a look"),
    POSSIBLE_DUPLICATE("Possible duplicate");

    private final String label;
    Status(String label) { this.label = label; }
    public String getLabel() { return label; }
}
