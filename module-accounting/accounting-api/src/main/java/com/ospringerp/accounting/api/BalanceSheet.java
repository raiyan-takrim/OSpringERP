package com.ospringerp.accounting.api;

import com.ospringerp.common.Money;
import java.time.LocalDate;
import java.util.List;

/**
 * Balance sheet (statement of financial position) at {@code asOf}.
 * <p>
 * Equity includes a computed "Net profit to date" line (all income minus all expenses up to {@code asOf}),
 * because profit is not yet transferred to Retained Earnings. So
 * {@code totalAssets == totalLiabilities + totalEquity} always holds for balanced books.
 */
public record BalanceSheet(LocalDate asOf, List<StatementLine> assets, List<StatementLine> liabilities,
                           List<StatementLine> equity, Money totalAssets, Money totalLiabilities, Money totalEquity) {

    public BalanceSheet {
        assets = List.copyOf(assets);
        liabilities = List.copyOf(liabilities);
        equity = List.copyOf(equity);
    }

    public Money totalLiabilitiesAndEquity() {
        return totalLiabilities.plus(totalEquity);
    }
}
