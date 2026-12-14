package com.ospringerp.accounting.core.service;

import static com.ospringerp.accounting.api.StandardAccounts.ACCOUNTS_RECEIVABLE;
import static com.ospringerp.accounting.api.StandardAccounts.SALES_REVENUE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ospringerp.accounting.api.JournalEntry;
import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.accounting.api.StandardAccounts;
import com.ospringerp.accounting.core.repository.InMemoryAccountRepository;
import com.ospringerp.accounting.core.repository.InMemoryJournalEntryRepository;
import com.ospringerp.accounting.core.seed.AccountingSeedData;
import com.ospringerp.common.Money;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AccountingServiceImplTest {

    private static final LocalDate DATE = LocalDate.of(2026, 12, 1);
    private static final Money HUNDRED = Money.of("100.00");

    private AccountingServiceImpl service;

    @BeforeEach
    void setUp() {
        InMemoryAccountRepository accounts = new InMemoryAccountRepository();
        AccountingSeedData.load(accounts);
        service = new AccountingServiceImpl(accounts, new InMemoryJournalEntryRepository());
    }

    @Test
    @DisplayName("TC-ACC-01 list returns the chart of accounts ordered by code")
    void listReturnsSeedData() {
        assertEquals(5, service.listAccounts().size());
        assertEquals("1000", service.listAccounts().get(0).id());
    }

    @Test
    @DisplayName("TC-ACC-02 every StandardAccounts code exists in the chart of accounts (contract)")
    void standardAccountsExist() {
        List<String> codes = service.listAccounts().stream().map(a -> a.id()).toList();
        Stream.of(StandardAccounts.CASH_AT_BANK, StandardAccounts.ACCOUNTS_RECEIVABLE,
                        StandardAccounts.ACCOUNTS_PAYABLE, StandardAccounts.SALES_REVENUE, StandardAccounts.PURCHASES)
                .forEach(code -> assertTrue(codes.contains(code), code));
    }

    @Test
    @DisplayName("TC-ACC-03 a balanced entry is posted with a new id")
    void postBalancedEntry() {
        JournalEntry entry = service.postJournalEntry("INV-003", DATE, "Customer invoice",
                List.of(JournalLine.debit(ACCOUNTS_RECEIVABLE, HUNDRED), JournalLine.credit(SALES_REVENUE, HUNDRED)));
        assertEquals("JE-001", entry.id());
        assertEquals("INV-003", entry.sourceDocumentId());
    }

    @Test
    @DisplayName("TC-ACC-04 unbalanced, one-line, two-sided or unknown-account entries are rejected")
    void rejectsInvalidEntries() {
        assertThrows(IllegalArgumentException.class, () -> service.postJournalEntry("X", DATE, "unbalanced",
                List.of(JournalLine.debit(ACCOUNTS_RECEIVABLE, HUNDRED), JournalLine.credit(SALES_REVENUE, Money.of("99.00")))));
        assertThrows(IllegalArgumentException.class, () -> service.postJournalEntry("X", DATE, "one line",
                List.of(JournalLine.debit(ACCOUNTS_RECEIVABLE, HUNDRED))));
        assertThrows(IllegalArgumentException.class, () -> service.postJournalEntry("X", DATE, "two-sided",
                List.of(new JournalLine(ACCOUNTS_RECEIVABLE, HUNDRED, HUNDRED), JournalLine.credit(SALES_REVENUE, HUNDRED))));
        assertThrows(IllegalArgumentException.class, () -> service.postJournalEntry("X", DATE, "unknown account",
                List.of(JournalLine.debit("9999", HUNDRED), JournalLine.credit(SALES_REVENUE, HUNDRED))));
    }
}
