package com.chatura.invoicechecker.checks;

import com.chatura.invoicechecker.model.Invoice;

/** Another invoice that looks like this one. "certain" means it should be treated as the same invoice. */
public record DuplicateMatch(Invoice other, boolean certain, String reason) { }
