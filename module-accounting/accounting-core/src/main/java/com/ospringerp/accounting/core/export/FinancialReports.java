package com.ospringerp.accounting.core.export;

import com.ospringerp.accounting.api.BalanceSheet;
import com.ospringerp.accounting.api.ProfitAndLoss;
import com.ospringerp.accounting.api.StatementLine;
import com.ospringerp.accounting.api.TrialBalance;
import com.ospringerp.accounting.api.TrialBalanceLine;
import com.ospringerp.accounting.core.export.ReportDocument.Row;
import com.ospringerp.common.Money;
import java.util.ArrayList;
import java.util.List;

/** Turns the financial statements into {@link ReportDocument}s for export. Same content as the console views. */
public final class FinancialReports {

    static final String COMPANY = "OSpringERP Furniture Sdn. Bhd. (demo)";

    private FinancialReports() {
    }

    public static ReportDocument trialBalance(TrialBalance tb) {
        List<Row> rows = new ArrayList<>();
        for (TrialBalanceLine l : tb.lines()) {
            rows.add(Row.of(l.accountCode(), l.accountName(), l.type().toString(), blankIfZero(l.debit()),
                    blankIfZero(l.credit())));
        }
        rows.add(Row.bold("", "TOTAL", "", tb.totalDebit(), tb.totalCredit()));
        String check = tb.totalDebit().equals(tb.totalCredit())
                ? "Debits equal credits." : "WARNING: debits do not equal credits!";
        return new ReportDocument("Trial Balance", COMPANY + " - as of " + tb.asOf(),
                List.of("Code", "Account", "Type", "Debit", "Credit"), rows, List.of(check));
    }

    public static ReportDocument profitAndLoss(ProfitAndLoss pl) {
        List<Row> rows = new ArrayList<>();
        section(rows, "INCOME", pl.income(), "Total income", pl.totalIncome());
        section(rows, "EXPENSES", pl.expenses(), "Total expenses", pl.totalExpenses());
        rows.add(Row.bold("", pl.netProfit().isNegative() ? "NET LOSS" : "NET PROFIT", pl.netProfit()));
        return new ReportDocument("Profit and Loss Statement",
                COMPANY + " - " + pl.from() + " to " + pl.to(), List.of("Code", "Account", "Amount"), rows, List.of());
    }

    public static ReportDocument balanceSheet(BalanceSheet bs) {
        List<Row> rows = new ArrayList<>();
        section(rows, "ASSETS", bs.assets(), "Total assets", bs.totalAssets());
        section(rows, "LIABILITIES", bs.liabilities(), "Total liabilities", bs.totalLiabilities());
        section(rows, "EQUITY", bs.equity(), "Total equity", bs.totalEquity());
        rows.add(Row.bold("", "TOTAL LIABILITIES AND EQUITY", bs.totalLiabilitiesAndEquity()));
        String check = bs.totalAssets().equals(bs.totalLiabilitiesAndEquity())
                ? "Assets equal liabilities plus equity." : "WARNING: the balance sheet does not balance!";
        return new ReportDocument("Balance Sheet", COMPANY + " - as of " + bs.asOf(),
                List.of("Code", "Account", "Amount"), rows, List.of(check));
    }

    private static void section(List<Row> rows, String heading, List<StatementLine> lines, String totalLabel,
                                Money total) {
        rows.add(Row.bold("", heading, ""));
        for (StatementLine l : lines) {
            rows.add(Row.of(l.accountCode(), "  " + l.accountName(), l.amount()));
        }
        rows.add(Row.bold("", totalLabel, total));
    }

    private static Object blankIfZero(Money money) {
        return money.equals(Money.ZERO) ? "" : money;
    }
}
