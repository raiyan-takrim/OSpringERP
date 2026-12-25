package com.ospringerp.accounting.api;

import com.ospringerp.common.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Key performance indicators. Income figures cover the period {@code from}..{@code to}; position figures
 * (cash, receivables, payables, current assets/liabilities) are balances at {@code to}.
 * <p>
 * All asset and liability accounts count as current (the chart has no long-term accounts).
 *
 * @param netMarginPercent net profit / revenue x 100, 2 decimals; {@code null} when there is no revenue
 * @param currentRatio     current assets / current liabilities, 2 decimals; {@code null} when there are no
 *                         liabilities
 * @param journalEntries   number of journal entries dated in the period
 * @param alerts           warnings for the owner; empty when all indicators are healthy
 */
public record KpiDashboard(LocalDate from, LocalDate to,
                           Money revenue, Money expenses, Money netProfit, BigDecimal netMarginPercent,
                           Money cash, Money receivables, Money payables,
                           Money currentAssets, Money currentLiabilities, BigDecimal currentRatio,
                           Money workingCapital, int journalEntries, List<String> alerts) {

    public KpiDashboard {
        alerts = List.copyOf(alerts);
    }
}
