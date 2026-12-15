package com.ospringerp.accounting.core.service;

import static com.ospringerp.accounting.api.StandardAccounts.ACCOUNTS_PAYABLE;
import static com.ospringerp.accounting.api.StandardAccounts.ACCOUNTS_RECEIVABLE;
import static com.ospringerp.accounting.api.StandardAccounts.CASH_AT_BANK;
import static com.ospringerp.accounting.api.StandardAccounts.PURCHASES;
import static com.ospringerp.accounting.api.StandardAccounts.SALES_REVENUE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ospringerp.accounting.api.Account;
import com.ospringerp.accounting.api.AccountType;
import com.ospringerp.accounting.api.JournalEntry;
import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.accounting.core.repository.InMemoryAccountRepository;
import com.ospringerp.accounting.core.repository.InMemoryClosedPeriodRepository;
import com.ospringerp.accounting.core.repository.InMemoryJournalEntryRepository;
import com.ospringerp.accounting.core.repository.InMemoryTaxCodeRepository;
import com.ospringerp.accounting.core.seed.AccountingSeedData;
import com.ospringerp.common.Money;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AccountingServiceImplTest {

    static final LocalDate TODAY = LocalDate.of(2026, 12, 16);
    static final LocalDate DATE = LocalDate.of(2026, 12, 1);
    static final Money HUNDRED = Money.of("100.00");

    private AccountingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = newService();
    }

    /** A service over fresh seed data, with "today" fixed at {@link #TODAY}. */
    static AccountingServiceImpl newService() {
        InMemoryAccountRepository accounts = new InMemoryAccountRepository();
        InMemoryJournalEntryRepository journal = new InMemoryJournalEntryRepository();
        InMemoryTaxCodeRepository taxCodes = new InMemoryTaxCodeRepository();
        AccountingSeedData.load(accounts, journal, taxCodes);
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        return new AccountingServiceImpl(accounts, journal, taxCodes, new InMemoryClosedPeriodRepository(), clock);
    }

    static Money balanceOf(AccountingServiceImpl service, String code) {
        return service.listAccounts().stream().filter(a -> a.id().equals(code)).findFirst().orElseThrow().balance();
    }

    @Test
    @DisplayName("TC-ACC-01 list returns the chart of accounts ordered by code")
    void listReturnsSeedData() {
        List<Account> accounts = service.listAccounts();
        assertEquals(AccountingSeedData.accounts().size(), accounts.size());
        assertEquals("1000", accounts.get(0).id());
        assertEquals("6000", accounts.get(accounts.size() - 1).id());
    }

    @Test
    @DisplayName("TC-ACC-02 every StandardAccounts code exists in the chart of accounts (contract)")
    void standardAccountsExist() {
        List<String> codes = service.listAccounts().stream().map(Account::id).toList();
        Stream.of(CASH_AT_BANK, ACCOUNTS_RECEIVABLE, ACCOUNTS_PAYABLE, SALES_REVENUE, PURCHASES)
                .forEach(code -> assertTrue(codes.contains(code), code));
    }

    @Test
    @DisplayName("TC-ACC-03 a balanced entry is posted with the next id")
    void postBalancedEntry() {
        JournalEntry entry = service.postJournalEntry("INV-003", DATE, "Customer invoice",
                List.of(JournalLine.debit(ACCOUNTS_RECEIVABLE, HUNDRED), JournalLine.credit(SALES_REVENUE, HUNDRED)));
        assertEquals("JE-007", entry.id());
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
        assertThrows(IllegalArgumentException.class, () -> service.postJournalEntry("X", null, "no date",
                List.of(JournalLine.debit(ACCOUNTS_RECEIVABLE, HUNDRED), JournalLine.credit(SALES_REVENUE, HUNDRED))));
    }

    @Test
    @DisplayName("TC-ACC-05 seeded balances come from the journal and the books balance")
    void seededBalancesAreBalanced() {
        assertEquals(Money.of("82520.00"), balanceOf(service, CASH_AT_BANK));
        assertEquals(Money.of("5840.00"), balanceOf(service, ACCOUNTS_RECEIVABLE));
        assertEquals(Money.of("4800.00"), balanceOf(service, ACCOUNTS_PAYABLE));
        assertEquals(Money.of("12210.00"), balanceOf(service, SALES_REVENUE));

        Money debitSide = Money.ZERO;
        Money creditSide = Money.ZERO;
        for (Account a : service.listAccounts()) {
            if (a.type().debitNormal()) {
                debitSide = debitSide.plus(a.balance());
            } else {
                creditSide = creditSide.plus(a.balance());
            }
        }
        assertEquals(debitSide, creditSide);
    }

    @Test
    @DisplayName("TC-ACC-06 posting increases debit-normal and credit-normal accounts on their normal side")
    void postingUpdatesBalances() {
        service.postJournalEntry("INV-003", DATE, "Customer invoice",
                List.of(JournalLine.debit(ACCOUNTS_RECEIVABLE, HUNDRED), JournalLine.credit(SALES_REVENUE, HUNDRED)));
        assertEquals(Money.of("5940.00"), balanceOf(service, ACCOUNTS_RECEIVABLE));
        assertEquals(Money.of("12310.00"), balanceOf(service, SALES_REVENUE));
        assertEquals(AccountType.ASSET, service.listAccounts().get(0).type());
    }
}
