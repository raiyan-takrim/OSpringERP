package com.ospringerp.accounting.core.service;

import static com.ospringerp.accounting.api.StandardAccounts.ACCOUNTS_RECEIVABLE;
import static com.ospringerp.accounting.api.StandardAccounts.SALES_REVENUE;
import static com.ospringerp.accounting.core.service.AccountingServiceImplTest.HUNDRED;
import static com.ospringerp.accounting.core.service.AccountingServiceImplTest.TODAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ospringerp.accounting.api.ClosedPeriod;
import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.accounting.api.PeriodClosedException;
import com.ospringerp.common.Money;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UC-ACC-05 Close and lock accounting periods. */
class PeriodClosingTest {

    private static final YearMonth OCTOBER = YearMonth.of(2026, 10);
    private static final YearMonth NOVEMBER = YearMonth.of(2026, 11);
    private static final List<JournalLine> INVOICE =
            List.of(JournalLine.debit(ACCOUNTS_RECEIVABLE, HUNDRED), JournalLine.credit(SALES_REVENUE, HUNDRED));

    private AccountingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = AccountingServiceImplTest.newService();
    }

    @Test
    @DisplayName("TC-ACC-26 a closed month rejects postings (an IllegalArgumentException, as the contract says); open months accept them")
    void closedPeriodRejectsPostings() {
        ClosedPeriod closed = service.closePeriod(NOVEMBER);
        assertEquals(TODAY, closed.closedOn());
        assertEquals(List.of(closed), service.listClosedPeriods());

        PeriodClosedException e = assertThrows(PeriodClosedException.class,
                () -> service.postJournalEntry("INV-9", LocalDate.of(2026, 11, 30), "Late invoice", INVOICE));
        assertEquals(NOVEMBER, e.period());
        assertTrue(e instanceof IllegalArgumentException);

        service.postJournalEntry("INV-9", LocalDate.of(2026, 12, 1), "Invoice", INVOICE); // December is open
        // reports over a closed period still work
        assertEquals(Money.of("3560.00"),
                service.profitAndLoss(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)).netProfit());
    }

    @Test
    @DisplayName("TC-ACC-27 cannot close the current month, a future month, an already closed month, or no month")
    void closeRules() {
        assertThrows(IllegalStateException.class, () -> service.closePeriod(YearMonth.from(TODAY)));
        assertThrows(IllegalStateException.class, () -> service.closePeriod(YearMonth.of(2027, 1)));
        service.closePeriod(NOVEMBER);
        assertThrows(IllegalStateException.class, () -> service.closePeriod(NOVEMBER));
        assertThrows(IllegalArgumentException.class, () -> service.closePeriod(null));
    }

    @Test
    @DisplayName("TC-ACC-28 reopen allows postings again; only the latest closed month can be reopened")
    void reopenRules() {
        service.closePeriod(OCTOBER);
        service.closePeriod(NOVEMBER);
        assertThrows(IllegalStateException.class, () -> service.reopenPeriod(OCTOBER)); // November still closed
        assertThrows(IllegalStateException.class, () -> service.reopenPeriod(YearMonth.of(2026, 9))); // not closed

        service.reopenPeriod(NOVEMBER);
        assertEquals(List.of(OCTOBER), service.listClosedPeriods().stream().map(ClosedPeriod::period).toList());
        service.postJournalEntry("INV-9", LocalDate.of(2026, 11, 30), "Correction", INVOICE);
        assertThrows(PeriodClosedException.class,
                () -> service.postJournalEntry("INV-9", LocalDate.of(2026, 10, 31), "Still locked", INVOICE));
    }
}
