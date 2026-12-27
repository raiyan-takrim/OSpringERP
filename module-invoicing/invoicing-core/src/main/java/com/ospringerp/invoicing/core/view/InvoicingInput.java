package com.ospringerp.invoicing.core.view;

import com.ospringerp.common.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** Parses typed amounts and dates, shared by Spring and OSGi. */
public final class InvoicingInput {

    private InvoicingInput() {
    }

    /** Allows at most 2 decimals, because Money rounds silently. */
    public static Money amount(String text) {
        if (!text.matches("-?\\d+(\\.\\d{1,2})?")) {
            throw new IllegalArgumentException("Invalid amount: " + text + " (use a number such as 1250.00)");
        }
        return new Money(new BigDecimal(text));
    }

    /** Blank gives the default. */
    public static Money amount(String text, Money defaultAmount) {
        return text.isBlank() ? defaultAmount : amount(text);
    }

    /** Blank gives the default. */
    public static LocalDate date(String text, LocalDate defaultDate) {
        if (text.isBlank()) {
            return defaultDate;
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid date: " + text + " (use yyyy-mm-dd, e.g. 2026-12-15)");
        }
    }
}
