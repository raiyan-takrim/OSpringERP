package com.ospringerp.invoicing.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.accounting.api.JournalEntry;
import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.common.Money;
import com.ospringerp.invoicing.api.AgingLine;
import com.ospringerp.invoicing.api.AgingReport;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.invoicing.api.InvoicePosting;
import com.ospringerp.invoicing.api.InvoiceStatus;
import com.ospringerp.invoicing.api.InvoiceType;
import com.ospringerp.invoicing.api.Payment;
import com.ospringerp.invoicing.api.PaymentResult;
import com.ospringerp.invoicing.api.PaymentTerm;
import com.ospringerp.invoicing.api.Reminder;
import com.ospringerp.invoicing.core.repository.InMemoryInvoiceRepository;
import com.ospringerp.invoicing.core.repository.InMemoryPaymentRepository;
import com.ospringerp.invoicing.core.repository.InMemoryReminderRepository;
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

    private final InMemoryInvoiceRepository repository = new InMemoryInvoiceRepository();
    private final InMemoryPaymentRepository payments = new InMemoryPaymentRepository();
    private final InMemoryReminderRepository reminders = new InMemoryReminderRepository();
    private InvoicingServiceImpl service;

    @BeforeEach
    void setUp() {
        InvoicingSeedData.load(repository);
        InvoicingSeedData.loadPayments(payments);
        service = serviceOn(TODAY);
    }

    /** The same data, seen on another day. */
    private InvoicingServiceImpl serviceOn(LocalDate today) {
        Clock clock = Clock.fixed(today.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        return new InvoicingServiceImpl(repository, payments, reminders, accountingService, clock);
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

    // ---------- UC-IVC-02 Validate invoice from draft to open ----------

    @Test
    @DisplayName("TC-IVC-13 validating a customer invoice posts Dr 1100 / Cr 4000 on the invoice date and opens it")
    void validateCustomerInvoice() {
        accountingReturnsEntry();
        Invoice draft = service.updateDraftInvoice(draftInvoice().id(), Money.of("2520.00"), TODAY.minusDays(4));

        InvoicePosting posting = service.validateInvoice(draft.id());

        assertEquals("JE-001", posting.journalEntryId());
        assertEquals(InvoiceStatus.OPEN, posting.invoice().status());
        assertEquals(draft.amount(), posting.invoice().amountDue());
        assertEquals(draft.dueDate(), posting.invoice().dueDate());
        assertEquals(posting.invoice(), service.findInvoice(draft.id()).orElseThrow());
        verify(accountingService).postJournalEntry(eq("INV-003"), eq(TODAY.minusDays(4)), anyString(),
                eq(List.of(JournalLine.debit("1100", draft.amount()), JournalLine.credit("4000", draft.amount()))));
    }

    @Test
    @DisplayName("TC-IVC-14 validating a vendor bill posts Dr 5000 / Cr 2000 and opens it")
    void validateVendorBill() {
        accountingReturnsEntry();
        Money amount = Money.of("1350.00");
        String id = service.createVendorBill("PO-002", "V-002", "Besi Kuat Hardware", amount).id();

        assertEquals(InvoiceStatus.OPEN, service.validateInvoice(id).invoice().status());
        verify(accountingService).postJournalEntry(eq("BILL-002"), eq(TODAY), anyString(),
                eq(List.of(JournalLine.debit("5000", amount), JournalLine.credit("2000", amount))));
    }

    @Test
    @DisplayName("TC-IVC-15 only DRAFT invoices can be validated; nothing is posted otherwise")
    void validateInvalid() {
        String cancelled = draftInvoice().id();
        service.cancelInvoice(cancelled);
        assertThrows(IllegalArgumentException.class, () -> service.validateInvoice("INV-999"));
        IllegalStateException open = assertThrows(IllegalStateException.class, () -> service.validateInvoice("INV-001"));
        assertEquals("INV-001 is OPEN: only DRAFT invoices can be validated", open.getMessage());
        assertThrows(IllegalStateException.class, () -> service.validateInvoice("INV-002"), "PAID");
        assertThrows(IllegalStateException.class, () -> service.validateInvoice(cancelled), "CANCELLED");
        verifyNoInteractions(accountingService);
    }

    @Test
    @DisplayName("TC-IVC-16 if Accounting refuses the entry, the invoice stays DRAFT and can still be edited")
    void accountingRefusesEntry() {
        when(accountingService.postJournalEntry(any(), any(), any(), any()))
                .thenThrow(new IllegalArgumentException("Period is closed"));
        Invoice draft = draftInvoice();
        assertThrows(IllegalArgumentException.class, () -> service.validateInvoice(draft.id()));
        assertEquals(draft, service.findInvoice(draft.id()).orElseThrow());
        service.updateDraftInvoice(draft.id(), Money.of("1.00"), TODAY);
    }

    @Test
    @DisplayName("TC-IVC-17 a validated invoice is posted once and can no longer be edited or cancelled")
    void validatedInvoiceIsLocked() {
        accountingReturnsEntry();
        String id = draftInvoice().id();
        service.validateInvoice(id);
        assertThrows(IllegalStateException.class, () -> service.validateInvoice(id));
        assertThrows(IllegalStateException.class, () -> service.updateDraftInvoice(id, Money.of("1.00"), TODAY));
        assertThrows(IllegalStateException.class, () -> service.cancelInvoice(id));
        verify(accountingService, times(1)).postJournalEntry(any(), any(), any(), any());
    }

    // ---------- UC-IVC-03 Register full or partial payments ----------

    @Test
    @DisplayName("TC-IVC-18 a full customer payment posts Dr 1000 / Cr 1100 and makes the invoice PAID")
    void payInFull() {
        accountingReturnsEntry();
        Money amount = Money.of("5840.00");
        PaymentResult result = service.registerPayment("INV-001", amount, TODAY);

        assertEquals(new Payment("PAY-002", "INV-001", TODAY, amount, "JE-001"), result.payment());
        assertEquals(InvoiceStatus.PAID, result.posting().invoice().status());
        assertEquals(Money.ZERO, result.posting().invoice().amountDue());
        assertEquals(result.posting().invoice(), service.findInvoice("INV-001").orElseThrow());
        assertEquals(Money.ZERO, service.outstandingAmount("C-003"));
        verify(accountingService).postJournalEntry(eq("PAY-002"), eq(TODAY), anyString(),
                eq(List.of(JournalLine.debit("1000", amount), JournalLine.credit("1100", amount))));
    }

    @Test
    @DisplayName("TC-IVC-19 partial payments make the invoice PARTIALLY_PAID, then PAID when nothing is due")
    void payInParts() {
        accountingReturnsEntry();
        Invoice partly = service.registerPayment("INV-001", Money.of("2000.00"), TODAY).posting().invoice();
        assertEquals(InvoiceStatus.PARTIALLY_PAID, partly.status());
        assertEquals(Money.of("3840.00"), partly.amountDue());
        assertEquals(Money.of("3840.00"), service.outstandingAmount("C-003"));

        Invoice paid = service.registerPayment("INV-001", Money.of("3840.00"), TODAY).posting().invoice();
        assertEquals(InvoiceStatus.PAID, paid.status());
        assertEquals(List.of("PAY-002", "PAY-003"),
                service.listPayments("INV-001").stream().map(Payment::id).toList());
        assertEquals(3, service.listPayments().size());
    }

    @Test
    @DisplayName("TC-IVC-20 a vendor bill payment posts Dr 2000 / Cr 1000")
    void payVendorBill() {
        accountingReturnsEntry();
        Money amount = Money.of("4800.00");
        assertEquals(InvoiceStatus.PAID, service.registerPayment("BILL-001", amount, TODAY).posting().invoice().status());
        verify(accountingService).postJournalEntry(eq("PAY-002"), eq(TODAY), anyString(),
                eq(List.of(JournalLine.debit("2000", amount), JournalLine.credit("1000", amount))));
    }

    @Test
    @DisplayName("TC-IVC-21 rejects overpayment, non-positive amounts and invalid dates; nothing is posted")
    void paymentInvalidValues() {
        Money ok = Money.of("10.00");
        assertPaymentRejected(Money.of("5840.01"), TODAY);
        assertPaymentRejected(Money.ZERO, TODAY);
        assertPaymentRejected(Money.of("-1.00"), TODAY);
        assertPaymentRejected(null, TODAY);
        assertPaymentRejected(ok, null);
        assertPaymentRejected(ok, TODAY.plusDays(1));
        assertPaymentRejected(ok, LocalDate.of(2026, 11, 17));
        assertEquals(Money.of("5840.00"), service.outstandingAmount("C-003"));
        verifyNoInteractions(accountingService);
    }

    @Test
    @DisplayName("TC-IVC-22 only OPEN or PARTIALLY_PAID invoices can be paid")
    void paymentInvalidStatus() {
        Money ok = Money.of("10.00");
        String id = draftInvoice().id();
        assertThrows(IllegalArgumentException.class, () -> service.registerPayment("INV-999", ok, TODAY));
        assertThrows(IllegalStateException.class, () -> service.registerPayment(id, ok, TODAY), "DRAFT");
        assertThrows(IllegalStateException.class, () -> service.registerPayment("INV-002", ok, TODAY), "PAID");
        service.cancelInvoice(id);
        assertThrows(IllegalStateException.class, () -> service.registerPayment(id, ok, TODAY), "CANCELLED");
        verifyNoInteractions(accountingService);
    }

    @Test
    @DisplayName("TC-IVC-23 if Accounting refuses the entry, no payment is saved and the invoice is unchanged")
    void accountingRefusesPayment() {
        when(accountingService.postJournalEntry(any(), any(), any(), any()))
                .thenThrow(new IllegalArgumentException("Period is closed"));
        Invoice before = service.findInvoice("INV-001").orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> service.registerPayment("INV-001", Money.of("10.00"), TODAY));
        assertEquals(before, service.findInvoice("INV-001").orElseThrow());
        assertTrue(service.listPayments("INV-001").isEmpty());
    }

    // ---------- UC-IVC-04 Calculate due dates from payment terms ----------

    @Test
    @DisplayName("TC-IVC-24 the due date is the invoice date plus the days of the chosen terms")
    void setPaymentTerm() {
        String id = draftInvoice().id();
        assertEquals(TODAY, service.setPaymentTerm(id, PaymentTerm.IMMEDIATE).dueDate());
        assertEquals(LocalDate.of(2026, 12, 21), service.setPaymentTerm(id, PaymentTerm.NET_7).dueDate());
        assertEquals(LocalDate.of(2026, 12, 28), service.setPaymentTerm(id, PaymentTerm.NET_14).dueDate());
        assertEquals(LocalDate.of(2027, 1, 13), service.setPaymentTerm(id, PaymentTerm.NET_30).dueDate());
        Invoice net60 = service.setPaymentTerm(id, PaymentTerm.NET_60);
        assertEquals(LocalDate.of(2027, 2, 12), net60.dueDate());
        assertEquals(net60, service.findInvoice(id).orElseThrow());
    }

    @Test
    @DisplayName("TC-IVC-25 the terms are kept when the invoice date changes")
    void termsKeptWhenDateChanges() {
        Invoice draft = service.setPaymentTerm(draftInvoice().id(), PaymentTerm.NET_14);
        Invoice updated = service.updateDraftInvoice(draft.id(), draft.amount(), TODAY.minusDays(10));
        assertEquals(TODAY.plusDays(4), updated.dueDate());
    }

    @Test
    @DisplayName("TC-IVC-26 rejects missing terms, unknown ids and invoices that are not DRAFT")
    void setPaymentTermInvalid() {
        Invoice draft = draftInvoice();
        assertThrows(IllegalArgumentException.class, () -> service.setPaymentTerm(draft.id(), null));
        assertThrows(IllegalArgumentException.class, () -> service.setPaymentTerm("INV-999", PaymentTerm.NET_7));
        assertThrows(IllegalStateException.class, () -> service.setPaymentTerm("INV-001", PaymentTerm.NET_7), "OPEN");
        assertEquals(draft, service.findInvoice(draft.id()).orElseThrow());
    }

    // ---------- UC-IVC-05 Send overdue invoice reminders ----------

    @Test
    @DisplayName("TC-IVC-27 an invoice is overdue from the day after its due date; vendor bills are not listed")
    void listOverdue() {
        assertTrue(service.listOverdueInvoices().isEmpty(), "BILL-001 is overdue, but it is not a customer invoice");
        assertTrue(serviceOn(LocalDate.of(2026, 12, 18)).listOverdueInvoices().isEmpty(), "due today");
        assertEquals(List.of("INV-001"),
                serviceOn(LocalDate.of(2026, 12, 19)).listOverdueInvoices().stream().map(Invoice::id).toList());
    }

    @Test
    @DisplayName("TC-IVC-28 sending reminders records the days overdue and the amount still due")
    void sendReminders() {
        accountingReturnsEntry();
        service.registerPayment("INV-001", Money.of("2000.00"), TODAY);
        LocalDate later = LocalDate.of(2026, 12, 28);
        InvoicingServiceImpl laterService = serviceOn(later);

        List<Reminder> sent = laterService.sendOverdueReminders();

        assertEquals(List.of(new Reminder("REM-001", "INV-001", "C-003", "Hotel Seri Pantai", later,
                LocalDate.of(2026, 12, 18), 10, Money.of("3840.00"))), sent);
        assertEquals(sent, laterService.listReminders());
    }

    @Test
    @DisplayName("TC-IVC-29 an invoice gets at most one reminder per day, and another on a later day")
    void oneReminderPerDay() {
        InvoicingServiceImpl day1 = serviceOn(LocalDate.of(2026, 12, 19));
        assertEquals(1, day1.sendOverdueReminders().size());
        assertTrue(day1.sendOverdueReminders().isEmpty());
        assertEquals("REM-002", serviceOn(LocalDate.of(2026, 12, 20)).sendOverdueReminders().get(0).id());
    }

    @Test
    @DisplayName("TC-IVC-30 no reminder for draft, cancelled or paid invoices")
    void noReminderWhenNothingOwed() {
        accountingReturnsEntry();
        service.registerPayment("INV-001", Money.of("5840.00"), TODAY);
        service.cancelInvoice(draftInvoice().id());
        draftInvoice();
        InvoicingServiceImpl muchLater = serviceOn(TODAY.plusYears(1));
        assertTrue(muchLater.sendOverdueReminders().isEmpty());
        assertTrue(muchLater.listReminders().isEmpty());
    }

    // ---------- UC-IVC-06 Generate AR/AP aging report ----------

    @Test
    @DisplayName("TC-IVC-31 AR and AP are reported separately, per partner, with totals")
    void agingSeparatesArAndAp() {
        AgingReport ar = service.agingReport(InvoiceType.CUSTOMER_INVOICE);
        assertEquals(TODAY, ar.asOf());
        assertEquals(List.of(new AgingLine("C-003", "Hotel Seri Pantai", Money.of("5840.00"),
                Money.ZERO, Money.ZERO, Money.ZERO, Money.ZERO)), ar.lines());

        AgingReport ap = service.agingReport(InvoiceType.VENDOR_BILL);
        assertEquals("V-001", ap.lines().get(0).partnerId());
        assertEquals(Money.of("4800.00"), ap.lines().get(0).days1To30(), "BILL-001 is 9 days overdue");
        assertEquals(Money.of("4800.00"), ap.totals().total());
    }

    @Test
    @DisplayName("TC-IVC-32 amounts move between groups exactly at 0/1, 30/31, 60/61 and 90/91 days overdue")
    void agingBoundaries() {
        Money due = Money.of("5840.00");
        assertEquals(due, arTotalsAfter(0).current());
        assertEquals(due, arTotalsAfter(1).days1To30());
        assertEquals(due, arTotalsAfter(30).days1To30());
        assertEquals(due, arTotalsAfter(31).days31To60());
        assertEquals(due, arTotalsAfter(60).days31To60());
        assertEquals(due, arTotalsAfter(61).days61To90());
        assertEquals(due, arTotalsAfter(90).days61To90());
        assertEquals(due, arTotalsAfter(91).over90());
        assertEquals(due, arTotalsAfter(500).over90());
    }

    @Test
    @DisplayName("TC-IVC-33 invoices of one partner are added up, using only the amount still due")
    void agingAddsUpPerPartner() {
        accountingReturnsEntry();
        service.registerPayment("INV-001", Money.of("840.00"), TODAY);
        String id = service.createCustomerInvoice("SO-005", "C-003", "Hotel Seri Pantai", Money.of("100.00")).id();
        service.updateDraftInvoice(id, Money.of("100.00"), TODAY.minusDays(20));
        service.setPaymentTerm(id, PaymentTerm.NET_7);
        service.validateInvoice(id);

        AgingReport report = service.agingReport(InvoiceType.CUSTOMER_INVOICE);
        assertEquals(1, report.lines().size());
        assertEquals(Money.of("5000.00"), report.lines().get(0).current());
        assertEquals(Money.of("100.00"), report.lines().get(0).days1To30());
        assertEquals(Money.of("5100.00"), report.totals().total());
    }

    @Test
    @DisplayName("TC-IVC-34 draft, cancelled and paid invoices are left out")
    void agingLeavesOutNotOwed() {
        accountingReturnsEntry();
        service.registerPayment("INV-001", Money.of("5840.00"), TODAY);
        service.cancelInvoice(draftInvoice().id());
        draftInvoice();
        AgingReport report = service.agingReport(InvoiceType.CUSTOMER_INVOICE);
        assertTrue(report.lines().isEmpty());
        assertEquals(Money.ZERO, report.totals().total());
    }

    /** AR totals the given number of days after INV-001 was due. */
    private AgingLine arTotalsAfter(int days) {
        return serviceOn(LocalDate.of(2026, 12, 18).plusDays(days)).agingReport(InvoiceType.CUSTOMER_INVOICE).totals();
    }

    private void assertPaymentRejected(Money amount, LocalDate date) {
        assertThrows(IllegalArgumentException.class, () -> service.registerPayment("INV-001", amount, date));
    }

    private void accountingReturnsEntry() {
        when(accountingService.postJournalEntry(any(), any(), any(), any())).thenAnswer(call -> new JournalEntry(
                "JE-001", call.getArgument(1), call.getArgument(0), call.getArgument(2), call.getArgument(3)));
    }

    private Invoice draftInvoice() {
        return service.createCustomerInvoice("SO-002", "C-002", "Syarikat Pejabat Moden", Money.of("2520.00"));
    }
}
