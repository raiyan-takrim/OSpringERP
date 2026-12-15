package com.ospringerp.accounting.core.view;

import com.ospringerp.accounting.api.Account;
import com.ospringerp.accounting.api.BalanceSheet;
import com.ospringerp.accounting.api.ClosedPeriod;
import com.ospringerp.accounting.api.JournalEntry;
import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.accounting.api.KpiDashboard;
import com.ospringerp.accounting.api.LedgerLine;
import com.ospringerp.accounting.api.ProfitAndLoss;
import com.ospringerp.accounting.api.StatementLine;
import com.ospringerp.accounting.api.TaxCalculation;
import com.ospringerp.accounting.api.TaxCode;
import com.ospringerp.accounting.api.TrialBalance;
import com.ospringerp.accounting.api.TrialBalanceLine;
import com.ospringerp.common.ConsoleTable;
import com.ospringerp.common.Money;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * All Accounting console output. The Spring menu and the OSGi Gogo commands BOTH print these strings, so the
 * same use case gives identical output in both runtimes. Never format output in the menu or the commands.
 */
public final class AccountingView {

    private static final String NL = System.lineSeparator();

    private AccountingView() {
    }

    // ------------------------------------------------------------------ UC-ACC-01 chart of accounts

    public static String accounts(List<Account> accounts) {
        ConsoleTable table = new ConsoleTable("Code", "Name", "Type", "Normal", "Balance", "Status");
        for (Account a : accounts) {
            table.addRow(a.id(), a.name(), a.type(), a.type().debitNormal() ? "Dr" : "Cr", a.balance(),
                    a.active() ? "Active" : "Inactive");
        }
        return "Chart of accounts" + NL + table.render();
    }

    /** One-line confirmation, e.g. {@code Account added: 6100 Utilities Expense (Expense, Active)}. */
    public static String accountChanged(String action, Account a) {
        return String.format("Account %s: %s %s (%s, %s), balance %s%n", action, a.id(), a.name(), a.type(),
                a.active() ? "Active" : "Inactive", a.balance());
    }

    // ------------------------------------------------------------------ UC-ACC-01 taxes

    public static String taxCodes(List<TaxCode> taxCodes) {
        ConsoleTable table = new ConsoleTable("Code", "Description", "Rate %");
        for (TaxCode t : taxCodes) {
            table.addRow(t.code(), t.description(), t.ratePercent());
        }
        return "Tax codes" + NL + table.render();
    }

    public static String taxCodeAdded(TaxCode t) {
        return String.format("Tax code added: %s %s (%s%%)%n", t.code(), t.description(), t.ratePercent());
    }

    public static String taxCalculation(TaxCalculation c) {
        ConsoleTable table = new ConsoleTable("Tax code", "Rate %", "Net", "Tax", "Gross");
        table.addRow(c.taxCode().code(), c.taxCode().ratePercent(), c.net(), c.tax(), c.gross());
        return "Tax calculation" + NL + table.render();
    }

    // ------------------------------------------------------------------ UC-ACC-02 journal and ledger

    public static String journal(List<JournalEntry> entries) {
        ConsoleTable table = new ConsoleTable("Entry", "Date", "Source", "Description", "Amount");
        for (JournalEntry e : entries) {
            table.addRow(e.id(), e.date(), e.sourceDocumentId(), e.description(), totalDebits(e));
        }
        return "Journal entries (" + entries.size() + ")" + NL + table.render();
    }

    /** One entry with its lines; {@code accounts} supplies the account names. */
    public static String journalEntry(JournalEntry e, List<Account> accounts) {
        Map<String, String> names = new HashMap<>();
        accounts.forEach(a -> names.put(a.id(), a.name()));
        ConsoleTable table = new ConsoleTable("Account", "Name", "Debit", "Credit");
        for (JournalLine line : e.lines()) {
            table.addRow(line.accountCode(), names.getOrDefault(line.accountCode(), "?"),
                    blankIfZero(line.debit()), blankIfZero(line.credit()));
        }
        table.addRow("", "Total", totalDebits(e), totalDebits(e));
        return String.format("Journal entry %s  date %s  source %s%n%s%n", e.id(), e.date(), e.sourceDocumentId(),
                e.description()) + table.render();
    }

    public static String posted(JournalEntry e, List<Account> accounts) {
        return "Posted." + NL + journalEntry(e, accounts);
    }

    public static String ledger(Account account, List<LedgerLine> lines) {
        ConsoleTable table = new ConsoleTable("Date", "Entry", "Source", "Description", "Debit", "Credit", "Balance");
        for (LedgerLine l : lines) {
            table.addRow(l.date(), l.entryId(), l.sourceDocumentId(), l.description(),
                    blankIfZero(l.debit()), blankIfZero(l.credit()), l.balance());
        }
        return String.format("Ledger %s %s (%s, normal side %s)%n", account.id(), account.name(), account.type(),
                account.type().debitNormal() ? "Dr" : "Cr") + table.render();
    }

    // ------------------------------------------------------------------ UC-ACC-03 financial statements

    public static String trialBalance(TrialBalance tb) {
        ConsoleTable table = new ConsoleTable("Code", "Account", "Type", "Debit", "Credit");
        for (TrialBalanceLine l : tb.lines()) {
            table.addRow(l.accountCode(), l.accountName(), l.type(), blankIfZero(l.debit()), blankIfZero(l.credit()));
        }
        table.addRow("", "TOTAL", "", tb.totalDebit(), tb.totalCredit());
        return "Trial balance as of " + tb.asOf() + NL + table.render()
                + (tb.totalDebit().equals(tb.totalCredit()) ? "Debits equal credits." : "WARNING: debits do not equal credits!")
                + NL;
    }

    public static String profitAndLoss(ProfitAndLoss pl) {
        ConsoleTable table = new ConsoleTable("Code", "Account", "Amount");
        section(table, "INCOME", pl.income(), "Total income", pl.totalIncome());
        section(table, "EXPENSES", pl.expenses(), "Total expenses", pl.totalExpenses());
        table.addRow("", pl.netProfit().isNegative() ? "NET LOSS" : "NET PROFIT", pl.netProfit());
        return "Profit and loss " + pl.from() + " to " + pl.to() + NL + table.render();
    }

    public static String balanceSheet(BalanceSheet bs) {
        ConsoleTable table = new ConsoleTable("Code", "Account", "Amount");
        section(table, "ASSETS", bs.assets(), "Total assets", bs.totalAssets());
        section(table, "LIABILITIES", bs.liabilities(), "Total liabilities", bs.totalLiabilities());
        section(table, "EQUITY", bs.equity(), "Total equity", bs.totalEquity());
        table.addRow("", "TOTAL LIABILITIES AND EQUITY", bs.totalLiabilitiesAndEquity());
        return "Balance sheet as of " + bs.asOf() + NL + table.render()
                + (bs.totalAssets().equals(bs.totalLiabilitiesAndEquity())
                        ? "Assets equal liabilities plus equity." : "WARNING: the balance sheet does not balance!")
                + NL;
    }

    // ------------------------------------------------------------------ UC-ACC-04 KPI dashboard

    public static String kpiDashboard(KpiDashboard k) {
        ConsoleTable table = new ConsoleTable("Indicator", "Value");
        table.addRow("Revenue", k.revenue());
        table.addRow("Expenses", k.expenses());
        table.addRow(k.netProfit().isNegative() ? "Net loss" : "Net profit", k.netProfit());
        table.addRow("Net margin", k.netMarginPercent() == null ? "n/a (no revenue)" : k.netMarginPercent() + " %");
        table.addRow("Cash at bank", k.cash());
        table.addRow("Accounts receivable", k.receivables());
        table.addRow("Accounts payable", k.payables());
        table.addRow("Current assets", k.currentAssets());
        table.addRow("Current liabilities", k.currentLiabilities());
        table.addRow("Current ratio", k.currentRatio() == null ? "n/a (no liabilities)" : k.currentRatio());
        table.addRow("Working capital", k.workingCapital());
        table.addRow("Journal entries", String.valueOf(k.journalEntries()));
        StringBuilder sb = new StringBuilder("KPI dashboard ").append(k.from()).append(" to ").append(k.to())
                .append(NL).append(table.render());
        if (k.alerts().isEmpty()) {
            sb.append("Alerts: none - all indicators are healthy.").append(NL);
        } else {
            sb.append("Alerts (").append(k.alerts().size()).append(")").append(NL);
            k.alerts().forEach(a -> sb.append("  ! ").append(a).append(NL));
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ UC-ACC-05 period closing

    public static String closedPeriods(List<ClosedPeriod> periods) {
        ConsoleTable table = new ConsoleTable("Period", "Closed on");
        for (ClosedPeriod p : periods) {
            table.addRow(p.period(), p.closedOn());
        }
        return "Closed accounting periods (postings are locked)" + NL + table.render();
    }

    public static String periodClosed(ClosedPeriod p) {
        return "Period " + p.period() + " closed on " + p.closedOn() + ". Postings dated in it are now rejected." + NL;
    }

    public static String periodReopened(YearMonth period) {
        return "Period " + period + " reopened. Postings dated in it are accepted again." + NL;
    }

    // ------------------------------------------------------------------ UC-ACC-06 export

    public static String exported(Path file) {
        return "Report exported to " + file + NL;
    }

    // ------------------------------------------------------------------ common

    public static String error(String message) {
        return "ERROR: " + message + NL;
    }

    /** Heading row, one row per line, then a total row. */
    private static void section(ConsoleTable table, String heading, List<StatementLine> lines, String totalLabel,
                                Money total) {
        table.addRow("", heading, "");
        for (StatementLine l : lines) {
            table.addRow(l.accountCode(), "  " + l.accountName(), l.amount());
        }
        table.addRow("", totalLabel, total);
    }

    private static Money totalDebits(JournalEntry e) {
        return e.lines().stream().map(JournalLine::debit).reduce(Money.ZERO, Money::plus);
    }

    private static Object blankIfZero(Money money) {
        return money.equals(Money.ZERO) ? "" : money;
    }
}
