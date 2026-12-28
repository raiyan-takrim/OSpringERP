package com.ospringerp.invoicing.core.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.ospringerp.common.Money;
import com.ospringerp.invoicing.api.PaymentTerm;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InvoicingInputTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);

    @Test
    @DisplayName("Amount: up to 2 decimals; anything else is rejected")
    void amount() {
        assertEquals(Money.of("1250.50"), InvoicingInput.amount("1250.50"));
        assertThrows(IllegalArgumentException.class, () -> InvoicingInput.amount("abc"));
        assertThrows(IllegalArgumentException.class, () -> InvoicingInput.amount("10.005"));
        assertThrows(IllegalArgumentException.class, () -> InvoicingInput.amount(""));
    }

    @Test
    @DisplayName("Date: yyyy-mm-dd; anything else is rejected")
    void date() {
        assertEquals(LocalDate.of(2026, 12, 15), InvoicingInput.date("2026-12-15", DAY));
        assertThrows(IllegalArgumentException.class, () -> InvoicingInput.date("15/12/2026", DAY));
    }

    @Test
    @DisplayName("Payment terms: the number in the list; anything else is rejected")
    void paymentTerm() {
        assertEquals(PaymentTerm.NET_7, InvoicingInput.paymentTerm("2"));
        assertThrows(IllegalArgumentException.class, () -> InvoicingInput.paymentTerm("0"));
        assertThrows(IllegalArgumentException.class, () -> InvoicingInput.paymentTerm("9"));
        assertThrows(IllegalArgumentException.class, () -> InvoicingInput.paymentTerm("abc"));
    }

    @Test
    @DisplayName("Blank amount or date keeps the default")
    void blankKeepsDefault() {
        assertEquals(Money.of("99.00"), InvoicingInput.amount("", Money.of("99.00")));
        assertEquals(DAY, InvoicingInput.date("", DAY));
    }
}
