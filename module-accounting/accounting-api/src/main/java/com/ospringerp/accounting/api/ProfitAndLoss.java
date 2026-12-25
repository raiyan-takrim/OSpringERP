package com.ospringerp.accounting.api;

import com.ospringerp.common.Money;
import java.time.LocalDate;
import java.util.List;

/**
 * Profit &amp; loss statement (income statement) for the dates {@code from} to {@code to}, both included.
 * {@code netProfit = totalIncome - totalExpenses}; negative means a net loss.
 */
public record ProfitAndLoss(LocalDate from, LocalDate to, List<StatementLine> income, List<StatementLine> expenses,
                            Money totalIncome, Money totalExpenses, Money netProfit) {

    public ProfitAndLoss {
        income = List.copyOf(income);
        expenses = List.copyOf(expenses);
    }
}
