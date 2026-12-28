package com.chatura.invoicechecker.checks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void readsNormalAmounts() {
        assertEquals(new BigDecimal("1234.50"), Money.parse("Rs. 1,234.50"));
        assertEquals(new BigDecimal("123456.00"), Money.parse("₹1,23,456.00"));
        assertEquals(new BigDecimal("500"), Money.parse("500/-"));
    }

    @Test
    void refusesToGuess() {
        assertNull(Money.parse("1.234,50"));
        assertNull(Money.parse("12,50"));
        assertNull(Money.parse("1O0.00")); // letter O, not zero
        assertNull(Money.parse(""));
        assertNull(Money.parse(null));
    }

    @Test
    void quantityMayHaveAUnit() {
        assertEquals(new BigDecimal("10"), Money.parseQuantity("10 hours"));
        assertEquals(new BigDecimal("2.5"), Money.parseQuantity("2.5 kg"));
    }

    @Test
    void showsCleanNumbers() {
        assertEquals("2", Money.show(new BigDecimal("2.0000")));
        assertEquals("450.50", Money.show(new BigDecimal("450.5000")));
        assertEquals("1000", Money.show(new BigDecimal("1000.00")));
    }
}
