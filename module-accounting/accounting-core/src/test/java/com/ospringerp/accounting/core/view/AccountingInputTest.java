package com.ospringerp.accounting.core.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.ospringerp.accounting.api.AccountType;
import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.common.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Input parsing shared by the Spring menu and the Gogo commands. */
class AccountingInputTest {

    @Test
    @DisplayName("TC-ACC-15 console input: amounts, percentages, types, dates and months parse the same in both runtimes")
    void parsesConsoleInput() {
        assertEquals(Money.of("1250.50"), AccountingInput.money("RM 1,250.50"));
        assertEquals(new BigDecimal("6.5"), AccountingInput.percent("6.5%"));
        assertEquals(AccountType.EXPENSE, AccountingInput.accountType(" expense "));
        LocalDate fallback = LocalDate.of(2026, 12, 16);
        assertEquals(fallback, AccountingInput.date("", fallback));
        assertEquals(LocalDate.of(2026, 11, 30), AccountingInput.date("2026-11-30", fallback));
        assertEquals(fallback, AccountingInput.date("today", fallback));
        assertEquals(YearMonth.of(2026, 11), AccountingInput.month("2026-11"));
        assertEquals(JournalLine.debit("6000", Money.of("150.00")), AccountingInput.journalLine("6000:D:150"));
        assertEquals(JournalLine.credit("1000", Money.of("150.00")), AccountingInput.journalLine(" 1000 cr 150.00 "));

        assertThrows(IllegalArgumentException.class, () -> AccountingInput.money("abc"));
        assertThrows(IllegalArgumentException.class, () -> AccountingInput.positiveMoney("0"));
        assertThrows(IllegalArgumentException.class, () -> AccountingInput.percent("ten"));
        assertThrows(IllegalArgumentException.class, () -> AccountingInput.accountType("cash"));
        assertThrows(IllegalArgumentException.class, () -> AccountingInput.date("30/11/2026", fallback));
        assertThrows(IllegalArgumentException.class, () -> AccountingInput.month("Nov 2026"));
        assertThrows(IllegalArgumentException.class, () -> AccountingInput.journalLine("6000:D"));
        assertThrows(IllegalArgumentException.class, () -> AccountingInput.journalLine("6000:X:150"));
        assertThrows(IllegalArgumentException.class, () -> AccountingInput.journalLine("6000:D:-5"));
    }
}
