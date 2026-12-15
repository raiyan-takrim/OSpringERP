package com.ospringerp.accounting.core.service;

import static com.ospringerp.accounting.api.StandardAccounts.CASH_AT_BANK;
import static com.ospringerp.accounting.api.StandardAccounts.SALES_REVENUE;
import static com.ospringerp.accounting.core.service.AccountingServiceImplTest.HUNDRED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ospringerp.accounting.api.AccountNotFoundException;
import com.ospringerp.accounting.api.JournalEntry;
import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.accounting.api.LedgerLine;
import com.ospringerp.accounting.api.StandardAccounts;
import com.ospringerp.common.Money;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UC-ACC-02 Post journal entries and review the journal / ledger. */
class JournalAndLedgerTest {

    private AccountingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = AccountingServiceImplTest.newService();
    }

    @Test
    @DisplayName("TC-ACC-16 posted entries are listed in posting order and can be found by id")
    void journalListsPostedEntries() {
        JournalEntry posted = service.postJournalEntry("PAY-001", LocalDate.of(2026, 12, 2), "Customer payment",
                List.of(JournalLine.debit(CASH_AT_BANK, HUNDRED),
                        JournalLine.credit(StandardAccounts.ACCOUNTS_RECEIVABLE, HUNDRED)));
        List<JournalEntry> journal = service.listJournalEntries();
        assertEquals(7, journal.size());
        assertEquals("JE-001", journal.get(0).id());
        assertEquals(posted, journal.get(6));
        assertEquals(posted, service.findJournalEntry("JE-007").orElseThrow());
        assertTrue(service.findJournalEntry("JE-999").isEmpty());
    }

    @Test
    @DisplayName("TC-ACC-17 ledger shows postings in date order with a running balance on the normal side")
    void ledgerRunningBalance() {
        // posted later but dated before the November entries: the ledger sorts it by date
        service.postJournalEntry("MANUAL", LocalDate.of(2026, 6, 1), "Cash sale",
                List.of(JournalLine.debit(CASH_AT_BANK, HUNDRED), JournalLine.credit(SALES_REVENUE, HUNDRED)));

        List<LedgerLine> cash = service.ledger(CASH_AT_BANK);
        assertEquals(List.of("JE-001", "JE-007", "JE-004", "JE-005", "JE-006"),
                cash.stream().map(LedgerLine::entryId).toList());
        assertEquals(Money.of("80000.00"), cash.get(0).balance());
        assertEquals(Money.of("80100.00"), cash.get(1).balance());
        assertEquals(Money.of("82620.00"), cash.get(cash.size() - 1).balance());

        List<LedgerLine> revenue = service.ledger(SALES_REVENUE); // credit-normal: credits increase it
        assertEquals(Money.of("12310.00"), revenue.get(revenue.size() - 1).balance());
    }

    @Test
    @DisplayName("TC-ACC-18 ledger of an unknown account is rejected; an unused account has an empty ledger")
    void ledgerRejectsUnknownAccount() {
        assertThrows(AccountNotFoundException.class, () -> service.ledger("9999"));
        assertTrue(service.ledger("3100").isEmpty());
    }
}
