package com.ospringerp.accounting.core.service;

import static com.ospringerp.accounting.api.StandardAccounts.ACCOUNTS_PAYABLE;
import static com.ospringerp.accounting.api.StandardAccounts.ACCOUNTS_RECEIVABLE;
import static com.ospringerp.accounting.api.StandardAccounts.PURCHASES;
import static com.ospringerp.accounting.api.StandardAccounts.SALES_REVENUE;
import static com.ospringerp.accounting.core.service.AccountingServiceImplTest.TODAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.accounting.api.KpiDashboard;
import com.ospringerp.common.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UC-ACC-04 Monitor KPI dashboard. */
class KpiDashboardTest {

    private static final LocalDate JAN_1 = LocalDate.of(2026, 1, 1);

    private AccountingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = AccountingServiceImplTest.newService();
    }

    @Test
    @DisplayName("TC-ACC-23 year-to-date KPIs are computed from the journal and a healthy business has no alerts")
    void yearToDateKpis() {
        KpiDashboard kpi = service.kpiDashboard(JAN_1, TODAY);
        assertEquals(Money.of("12210.00"), kpi.revenue());
        assertEquals(Money.of("8650.00"), kpi.expenses());
        assertEquals(Money.of("3560.00"), kpi.netProfit());
        assertEquals(new BigDecimal("29.16"), kpi.netMarginPercent());
        assertEquals(Money.of("82520.00"), kpi.cash());
        assertEquals(Money.of("5840.00"), kpi.receivables());
        assertEquals(Money.of("4800.00"), kpi.payables());
        assertEquals(Money.of("88360.00"), kpi.currentAssets());
        assertEquals(new BigDecimal("18.41"), kpi.currentRatio());
        assertEquals(Money.of("83560.00"), kpi.workingCapital());
        assertEquals(6, kpi.journalEntries());
        assertTrue(kpi.alerts().isEmpty(), kpi.alerts().toString());
    }

    @Test
    @DisplayName("TC-ACC-24 alerts warn about a net loss, a current ratio below 1, cash below payables and high receivables")
    void alertsFire() {
        Money big = Money.of("100000.00");
        service.postJournalEntry("BILL-9", LocalDate.of(2026, 12, 1), "Large purchase on credit",
                List.of(JournalLine.debit(PURCHASES, big), JournalLine.credit(ACCOUNTS_PAYABLE, big)));
        KpiDashboard loss = service.kpiDashboard(JAN_1, TODAY);
        assertEquals(new BigDecimal("0.84"), loss.currentRatio());
        assertEquals(3, loss.alerts().size(), loss.alerts().toString());
        assertTrue(loss.alerts().get(0).startsWith("Net loss of RM 96,440.00"));

        Money sale = Money.of("1000.00");
        service.postJournalEntry("INV-9", LocalDate.of(2026, 12, 10), "Credit sale",
                List.of(JournalLine.debit(ACCOUNTS_RECEIVABLE, sale), JournalLine.credit(SALES_REVENUE, sale)));
        KpiDashboard december = service.kpiDashboard(LocalDate.of(2026, 12, 10), TODAY);
        assertTrue(december.alerts().stream().anyMatch(a -> a.startsWith("Receivables")), december.alerts().toString());
    }

    @Test
    @DisplayName("TC-ACC-25 a period without revenue has no net margin; an invalid period is rejected")
    void noRevenueAndInvalidPeriod() {
        KpiDashboard december = service.kpiDashboard(LocalDate.of(2026, 12, 1), TODAY);
        assertEquals(Money.ZERO, december.revenue());
        assertNull(december.netMarginPercent());
        assertEquals(0, december.journalEntries());
        assertThrows(IllegalArgumentException.class, () -> service.kpiDashboard(TODAY, JAN_1));
        assertThrows(IllegalArgumentException.class, () -> service.kpiDashboard(JAN_1, null));
    }
}
