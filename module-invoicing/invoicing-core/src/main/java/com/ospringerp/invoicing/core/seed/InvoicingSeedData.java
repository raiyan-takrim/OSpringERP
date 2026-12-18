package com.ospringerp.invoicing.core.seed;

import com.ospringerp.common.Money;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.invoicing.api.InvoiceStatus;
import com.ospringerp.invoicing.api.InvoiceType;
import com.ospringerp.invoicing.api.Payment;
import com.ospringerp.invoicing.core.repository.InvoiceRepository;
import com.ospringerp.invoicing.core.repository.PaymentRepository;
import java.time.LocalDate;
import java.util.List;

/**
 * Demo invoices and bills (fictional). Ids come from other modules' seed data:
 * sources SO-... (SalesSeedData) and PO-... (ProcurementSeedData), partners C-... and V-...
 */
public final class InvoicingSeedData {

    private InvoicingSeedData() {
    }

    public static List<Invoice> data() {
        return List.of(
                new Invoice("INV-001", InvoiceType.CUSTOMER_INVOICE, "SO-003", "C-003", "Hotel Seri Pantai",
                        LocalDate.of(2026, 11, 18), LocalDate.of(2026, 12, 18), InvoiceStatus.OPEN,
                        Money.of("5840.00"), Money.ZERO),
                new Invoice("INV-002", InvoiceType.CUSTOMER_INVOICE, "SO-004", "C-001", "Kedai Perabot Jaya",
                        LocalDate.of(2026, 10, 20), LocalDate.of(2026, 11, 19), InvoiceStatus.PAID,
                        Money.of("1850.00"), Money.of("1850.00")),
                new Invoice("BILL-001", InvoiceType.VENDOR_BILL, "PO-001", "V-001", "Timber Supply Sdn Bhd",
                        LocalDate.of(2026, 11, 5), LocalDate.of(2026, 12, 5), InvoiceStatus.OPEN,
                        Money.of("4800.00"), Money.ZERO));
    }

    public static void load(InvoiceRepository repository) {
        data().forEach(repository::save);
    }

    /** The payment that made INV-002 PAID. */
    public static void loadPayments(PaymentRepository repository) {
        repository.save(new Payment("PAY-001", "INV-002", LocalDate.of(2026, 11, 16), Money.of("1850.00"), null));
    }
}
