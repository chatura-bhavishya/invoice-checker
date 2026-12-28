package com.chatura.invoicechecker.checks;

import java.util.List;

/** Everything the review page needs to know: the checks, the lookalikes and the overall status. */
public record Assessment(List<Check> checks, List<DuplicateMatch> duplicates) {

    public Status status() {
        if (duplicates.stream().anyMatch(DuplicateMatch::certain)) return Status.POSSIBLE_DUPLICATE;
        if (!duplicates.isEmpty() || checks.stream().anyMatch(c -> !c.passed())) return Status.NEEDS_LOOK;
        return Status.CHECKS_PASSED;
    }
}
