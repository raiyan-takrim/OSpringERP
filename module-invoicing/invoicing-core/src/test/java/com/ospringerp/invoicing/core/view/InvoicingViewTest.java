package com.ospringerp.invoicing.core.view;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ospringerp.common.Money;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.invoicing.api.InvoiceStatus;
import com.ospringerp.invoicing.api.InvoiceType;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InvoicingViewTest {

    @Test
    @DisplayName("TC-IVC-10 a cancelled invoice shows its original amount and \"-\" as due, unlike a paid one")
    void cancelledIsNotShownAsPaid() {
        String list = InvoicingView.list(List.of(invoice(InvoiceStatus.CANCELLED, Money.ZERO)));
        assertTrue(list.contains("CANCELLED"));
        assertTrue(list.contains("RM 2,520.00"));
        assertFalse(list.contains("RM 0.00"));

        String detail = InvoicingView.detail(invoice(InvoiceStatus.CANCELLED, Money.ZERO));
        assertTrue(detail.contains("[CANCELLED]"));
        assertTrue(detail.contains("Amount:       RM 2,520.00"));
        assertTrue(detail.contains("Amount due:   -"));

        String paid = InvoicingView.detail(invoice(InvoiceStatus.PAID, Money.of("2520.00")));
        assertTrue(paid.contains("Amount due:   RM 0.00"));
    }

    @Test
    @DisplayName("TC-IVC-24 the detail view shows the payment terms")
    void showsTerms() {
        assertTrue(InvoicingView.detail(invoice(InvoiceStatus.DRAFT, Money.ZERO)).contains("Terms:        Net 30"));
    }

    private static Invoice invoice(InvoiceStatus status, Money paid) {
        LocalDate date = LocalDate.of(2026, 12, 14);
        return new Invoice("INV-003", InvoiceType.CUSTOMER_INVOICE, "SO-002", "C-002", "Syarikat Pejabat Moden",
                date, date.plusDays(30), status, Money.of("2520.00"), paid);
    }
}
