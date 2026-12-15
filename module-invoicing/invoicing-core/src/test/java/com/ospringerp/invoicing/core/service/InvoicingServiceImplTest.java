package com.ospringerp.invoicing.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.common.Money;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.invoicing.api.InvoiceStatus;
import com.ospringerp.invoicing.api.InvoiceType;
import com.ospringerp.invoicing.core.repository.InMemoryInvoiceRepository;
import com.ospringerp.invoicing.core.seed.InvoicingSeedData;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Invoicing tested in isolation: Accounting is a Mockito mock of its API. */
@ExtendWith(MockitoExtension.class)
class InvoicingServiceImplTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 14);

    @Mock
    private AccountingService accountingService;

    private InvoicingServiceImpl service;

    @BeforeEach
    void setUp() {
        InMemoryInvoiceRepository repository = new InMemoryInvoiceRepository();
        InvoicingSeedData.load(repository);
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new InvoicingServiceImpl(repository, accountingService, clock);
    }

    @Test
    @DisplayName("TC-IVC-01 list returns all seed invoices ordered by id")
    void listReturnsSeedData() {
        assertEquals(3, service.listInvoices().size());
        assertEquals("BILL-001", service.listInvoices().get(0).id());
    }

    @Test
    @DisplayName("TC-IVC-02 createCustomerInvoice makes a DRAFT invoice due in 30 days with the next id")
    void createCustomerInvoice() {
        Invoice invoice = service.createCustomerInvoice("SO-002", "C-002", "Syarikat Pejabat Moden", Money.of("2520.00"));
        assertEquals("INV-003", invoice.id());
        assertEquals(InvoiceType.CUSTOMER_INVOICE, invoice.type());
        assertEquals(InvoiceStatus.DRAFT, invoice.status());
        assertEquals(TODAY.plusDays(30), invoice.dueDate());
        assertEquals(invoice, service.findInvoiceBySource("SO-002").orElseThrow());
    }

    @Test
    @DisplayName("TC-IVC-03 createVendorBill makes the next BILL id")
    void createVendorBill() {
        assertEquals("BILL-002", service.createVendorBill("PO-002", "V-002", "Besi Kuat Hardware", Money.of("1350.00")).id());
    }

    @Test
    @DisplayName("TC-IVC-04 rejects non-positive amounts and invoicing the same order twice")
    void rejectsInvalid() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createCustomerInvoice("SO-002", "C-002", "X", Money.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> service.createCustomerInvoice("SO-003", "C-003", "Hotel Seri Pantai", Money.of("1.00")));
    }

    @Test
    @DisplayName("TC-IVC-05 outstandingAmount sums unpaid invoices of one partner")
    void outstandingAmount() {
        assertEquals(Money.of("5840.00"), service.outstandingAmount("C-003"));
        assertEquals(Money.ZERO, service.outstandingAmount("C-001"), "INV-002 is paid");
        service.createCustomerInvoice("SO-005", "C-001", "Kedai Perabot Jaya", Money.of("100.00"));
        assertEquals(Money.of("100.00"), service.outstandingAmount("C-001"));
        assertTrue(service.findInvoiceBySource("SO-999").isEmpty());
    }

    // ---------- UC-IVC-01 Manage customer invoices and vendor bills ----------

    @Test
    @DisplayName("TC-IVC-06 list by type returns only customer invoices or only vendor bills")
    void listByType() {
        assertEquals(List.of("INV-001", "INV-002"),
                service.listInvoices(InvoiceType.CUSTOMER_INVOICE).stream().map(Invoice::id).toList());
        assertEquals(List.of("BILL-001"),
                service.listInvoices(InvoiceType.VENDOR_BILL).stream().map(Invoice::id).toList());
    }

    @Test
    @DisplayName("TC-IVC-07 findInvoice returns the invoice, or empty for an unknown id")
    void findInvoice() {
        assertEquals("SO-003", service.findInvoice("INV-001").orElseThrow().sourceDocumentId());
        assertTrue(service.findInvoice("INV-999").isEmpty());
        assertTrue(service.findInvoice(null).isEmpty());
    }

    @Test
    @DisplayName("TC-IVC-08 editing a draft changes amount and date, and the due date moves with the date")
    void updateDraft() {
        Invoice draft = draftInvoice();
        Invoice updated = service.updateDraftInvoice(draft.id(), Money.of("2000.50"), TODAY.minusDays(4));
        assertEquals(Money.of("2000.50"), updated.amount());
        assertEquals(TODAY.minusDays(4), updated.invoiceDate());
        assertEquals(TODAY.plusDays(26), updated.dueDate());
        assertEquals(InvoiceStatus.DRAFT, updated.status());
        assertEquals(draft.partnerId(), updated.partnerId());
        assertEquals(updated, service.findInvoice(draft.id()).orElseThrow());
        assertEquals(Money.of("2000.50"), service.outstandingAmount("C-002"));
    }

    @Test
    @DisplayName("TC-IVC-09 edit rejects invalid values, unknown ids and non-draft invoices; nothing changes")
    void updateDraftInvalid() {
        Invoice draft = draftInvoice();
        Money amount = Money.of("10.00");
        assertThrows(IllegalArgumentException.class, () -> service.updateDraftInvoice(draft.id(), Money.ZERO, TODAY));
        assertThrows(IllegalArgumentException.class, () -> service.updateDraftInvoice(draft.id(), Money.of("-1.00"), TODAY));
        assertThrows(IllegalArgumentException.class, () -> service.updateDraftInvoice(draft.id(), null, TODAY));
        assertThrows(IllegalArgumentException.class, () -> service.updateDraftInvoice(draft.id(), amount, null));
        assertThrows(IllegalArgumentException.class, () -> service.updateDraftInvoice(draft.id(), amount, TODAY.plusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> service.updateDraftInvoice("INV-999", amount, TODAY));
        assertThrows(IllegalStateException.class, () -> service.updateDraftInvoice("INV-001", amount, TODAY), "OPEN");
        assertEquals(draft, service.findInvoice(draft.id()).orElseThrow());
    }

    @Test
    @DisplayName("TC-IVC-10 cancelling a draft keeps it, clears the debt and lets the order be invoiced again")
    void cancelDraft() {
        Invoice draft = draftInvoice();
        assertEquals(InvoiceStatus.CANCELLED, service.cancelInvoice(draft.id()).status());
        assertEquals(InvoiceStatus.CANCELLED, service.findInvoice(draft.id()).orElseThrow().status());
        assertEquals(Money.ZERO, service.outstandingAmount("C-002"));
        assertTrue(service.findInvoiceBySource("SO-002").isEmpty());
        assertEquals("INV-004", draftInvoice().id(), "the cancelled id is not reused");
    }

    @Test
    @DisplayName("TC-IVC-11 cancel rejects unknown ids and invoices that are not DRAFT")
    void cancelInvalid() {
        assertThrows(IllegalArgumentException.class, () -> service.cancelInvoice("INV-999"));
        IllegalStateException open = assertThrows(IllegalStateException.class, () -> service.cancelInvoice("INV-001"));
        assertEquals("INV-001 is OPEN: only DRAFT invoices can be cancelled", open.getMessage());
        assertThrows(IllegalStateException.class, () -> service.cancelInvoice("INV-002"), "PAID");
        String id = draftInvoice().id();
        service.cancelInvoice(id);
        assertThrows(IllegalStateException.class, () -> service.cancelInvoice(id), "already cancelled");
    }

    @Test
    @DisplayName("TC-IVC-12 create rejects a missing source document, partner id or partner name")
    void createRequiresText() {
        Money amount = Money.of("10.00");
        assertThrows(IllegalArgumentException.class, () -> service.createCustomerInvoice(" ", "C-002", "X", amount));
        assertThrows(IllegalArgumentException.class, () -> service.createCustomerInvoice("SO-002", null, "X", amount));
        assertThrows(IllegalArgumentException.class, () -> service.createVendorBill("PO-002", "V-002", "", amount));
        assertEquals(3, service.listInvoices().size());
    }

    private Invoice draftInvoice() {
        return service.createCustomerInvoice("SO-002", "C-002", "Syarikat Pejabat Moden", Money.of("2520.00"));
    }
}
