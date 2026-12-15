package com.ospringerp.accounting.core.view;

import com.ospringerp.accounting.api.Account;
import com.ospringerp.accounting.api.JournalEntry;
import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.accounting.api.LedgerLine;
import com.ospringerp.accounting.api.TaxCalculation;
import com.ospringerp.accounting.api.TaxCode;
import com.ospringerp.common.ConsoleTable;
import com.ospringerp.common.Money;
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

    // ------------------------------------------------------------------ common

    public static String error(String message) {
        return "ERROR: " + message + NL;
    }

    private static Money totalDebits(JournalEntry e) {
        return e.lines().stream().map(JournalLine::debit).reduce(Money.ZERO, Money::plus);
    }

    private static Object blankIfZero(Money money) {
        return money.equals(Money.ZERO) ? "" : money;
    }
}
