package com.ospringerp.accounting.core.service;

import static com.ospringerp.accounting.core.service.AccountingServiceImplTest.DATE;
import static com.ospringerp.accounting.core.service.AccountingServiceImplTest.HUNDRED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ospringerp.accounting.api.Account;
import com.ospringerp.accounting.api.AccountNotFoundException;
import com.ospringerp.accounting.api.AccountType;
import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.accounting.api.StandardAccounts;
import com.ospringerp.common.Money;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UC-ACC-01 Manage chart of accounts. */
class ChartOfAccountsTest {

    private AccountingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = AccountingServiceImplTest.newService();
    }

    @Test
    @DisplayName("TC-ACC-07 add a valid account: active, zero balance, listed in code order")
    void addAccount() {
        Account added = service.addAccount("6100", "  Utilities Expense ", AccountType.EXPENSE);
        assertEquals("Utilities Expense", added.name());
        assertEquals(Money.ZERO, added.balance());
        assertTrue(added.active());
        List<String> codes = service.listAccounts().stream().map(Account::id).toList();
        assertEquals("6100", codes.get(codes.size() - 1));
        assertTrue(service.findAccount("6100").isPresent());
    }

    @Test
    @DisplayName("TC-ACC-08 add account rejects bad code, duplicate code, wrong type range and blank name")
    void addAccountRejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> service.addAccount("61", "Short", AccountType.EXPENSE));
        assertThrows(IllegalArgumentException.class, () -> service.addAccount("61A0", "Letters", AccountType.EXPENSE));
        assertThrows(IllegalArgumentException.class, () -> service.addAccount("0100", "Zero", AccountType.ASSET));
        assertThrows(IllegalArgumentException.class, () -> service.addAccount("1000", "Duplicate", AccountType.ASSET));
        assertThrows(IllegalArgumentException.class, () -> service.addAccount("6100", "Wrong type", AccountType.ASSET));
        assertThrows(IllegalArgumentException.class, () -> service.addAccount("6100", " ", AccountType.EXPENSE));
        assertThrows(IllegalArgumentException.class, () -> service.addAccount("6100", "No type", null));
    }

    @Test
    @DisplayName("TC-ACC-09 rename keeps code and balance; unknown code or blank name is rejected")
    void renameAccount() {
        Account renamed = service.renameAccount("1000", "Maybank Current Account");
        assertEquals("Maybank Current Account", renamed.name());
        assertEquals(Money.of("82520.00"), renamed.balance());
        assertThrows(AccountNotFoundException.class, () -> service.renameAccount("9999", "Nothing"));
        assertThrows(IllegalArgumentException.class, () -> service.renameAccount("1000", ""));
    }

    @Test
    @DisplayName("TC-ACC-10 a deactivated account rejects postings until it is reactivated")
    void deactivateAndReactivate() {
        service.addAccount("6100", "Utilities Expense", AccountType.EXPENSE);
        assertFalse(service.deactivateAccount("6100").active());
        List<JournalLine> lines = List.of(JournalLine.debit("6100", HUNDRED),
                JournalLine.credit(StandardAccounts.CASH_AT_BANK, HUNDRED));
        assertThrows(IllegalArgumentException.class, () -> service.postJournalEntry("BILL-9", DATE, "Electricity", lines));

        assertTrue(service.reactivateAccount("6100").active());
        service.postJournalEntry("BILL-9", DATE, "Electricity", lines);
        assertEquals(HUNDRED, service.findAccount("6100").orElseThrow().balance());
    }

    @Test
    @DisplayName("TC-ACC-11 cannot deactivate a standard account, an account with a balance, or twice")
    void deactivateRules() {
        assertThrows(IllegalStateException.class, () -> service.deactivateAccount(StandardAccounts.PURCHASES));
        assertThrows(IllegalStateException.class, () -> service.deactivateAccount("6000")); // rent: RM 2,500
        assertThrows(AccountNotFoundException.class, () -> service.deactivateAccount("9999"));
        service.deactivateAccount("3100");
        assertThrows(IllegalStateException.class, () -> service.deactivateAccount("3100"));
        assertThrows(IllegalStateException.class, () -> service.reactivateAccount("1000"));
    }
}
