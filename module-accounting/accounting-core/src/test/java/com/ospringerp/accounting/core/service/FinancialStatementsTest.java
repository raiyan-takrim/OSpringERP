package com.ospringerp.accounting.core.service;

import static com.ospringerp.accounting.api.StandardAccounts.CASH_AT_BANK;
import static com.ospringerp.accounting.api.StandardAccounts.PURCHASES;
import static com.ospringerp.accounting.api.StandardAccounts.SALES_REVENUE;
import static com.ospringerp.accounting.core.service.AccountingServiceImplTest.TODAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ospringerp.accounting.api.BalanceSheet;
import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.accounting.api.ProfitAndLoss;
import com.ospringerp.accounting.api.StatementLine;
import com.ospringerp.accounting.api.TrialBalance;
import com.ospringerp.common.Money;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UC-ACC-03 Generate profit &amp; loss and balance sheet statements. */
class FinancialStatementsTest {

    private static final LocalDate NOV_1 = LocalDate.of(2026, 11, 1);
    private static final LocalDate NOV_30 = LocalDate.of(2026, 11, 30);

    private AccountingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = AccountingServiceImplTest.newService();
    }

    @Test
    @DisplayName("TC-ACC-19 trial balance lists non-zero accounts and total debits equal total credits")
    void trialBalanceBalances() {
        TrialBalance tb = service.trialBalance(TODAY);
        assertEquals(Money.of("97010.00"), tb.totalDebit());
        assertEquals(tb.totalDebit(), tb.totalCredit());
        assertEquals(List.of("1000", "1100", "2000", "3000", "4000", "5000", "6000"),
                tb.lines().stream().map(l -> l.accountCode()).toList());

        TrialBalance beforeNovember = service.trialBalance(LocalDate.of(2026, 10, 31));
        assertEquals(Money.of("80000.00"), beforeNovember.totalDebit());
        assertEquals(2, beforeNovember.lines().size());
    }

    @Test
    @DisplayName("TC-ACC-20 profit and loss for November: income, expenses and net profit")
    void profitAndLossForNovember() {
        ProfitAndLoss pl = service.profitAndLoss(NOV_1, NOV_30);
        assertEquals(List.of(new StatementLine(SALES_REVENUE, "Sales Revenue", Money.of("12210.00"))), pl.income());
        assertEquals(List.of(PURCHASES, "6000"), pl.expenses().stream().map(StatementLine::accountCode).toList());
        assertEquals(Money.of("12210.00"), pl.totalIncome());
        assertEquals(Money.of("8650.00"), pl.totalExpenses());
        assertEquals(Money.of("3560.00"), pl.netProfit());
    }

    @Test
    @DisplayName("TC-ACC-21 profit and loss: entries outside the range are excluded, a loss is negative, bad range is rejected")
    void profitAndLossRangeAndLoss() {
        service.postJournalEntry("BILL-9", LocalDate.of(2026, 12, 5), "Rent, December",
                List.of(JournalLine.debit("6000", Money.of("2500.00")), JournalLine.credit(CASH_AT_BANK, Money.of("2500.00"))));
        ProfitAndLoss december = service.profitAndLoss(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        assertTrue(december.income().isEmpty());
        assertEquals(Money.of("-2500.00"), december.netProfit());
        assertEquals(Money.of("3560.00"), service.profitAndLoss(NOV_1, NOV_30).netProfit()); // December excluded

        assertThrows(IllegalArgumentException.class, () -> service.profitAndLoss(NOV_30, NOV_1));
        assertThrows(IllegalArgumentException.class, () -> service.profitAndLoss(null, NOV_30));
    }

    @Test
    @DisplayName("TC-ACC-22 balance sheet: assets equal liabilities plus equity including net profit to date")
    void balanceSheetBalances() {
        BalanceSheet bs = service.balanceSheet(TODAY);
        assertEquals(Money.of("88360.00"), bs.totalAssets());
        assertEquals(Money.of("4800.00"), bs.totalLiabilities());
        assertEquals(Money.of("83560.00"), bs.totalEquity());
        assertEquals(bs.totalAssets(), bs.totalLiabilitiesAndEquity());
        StatementLine profit = bs.equity().get(bs.equity().size() - 1);
        assertEquals(AccountingServiceImpl.NET_PROFIT_TO_DATE, profit.accountName());
        assertEquals(Money.of("3560.00"), profit.amount());

        BalanceSheet opening = service.balanceSheet(LocalDate.of(2026, 1, 1));
        assertEquals(Money.of("80000.00"), opening.totalAssets());
        assertEquals(1, opening.equity().size()); // no profit yet: only Owner's Capital

        assertThrows(IllegalArgumentException.class, () -> service.balanceSheet(null));
    }
}
