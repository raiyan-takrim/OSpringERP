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
}
