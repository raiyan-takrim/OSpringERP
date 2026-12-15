package com.ospringerp.accounting.core.view;

import com.ospringerp.accounting.api.Account;
import com.ospringerp.accounting.api.TaxCalculation;
import com.ospringerp.accounting.api.TaxCode;
import com.ospringerp.common.ConsoleTable;
import java.util.List;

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

    // ------------------------------------------------------------------ common

    public static String error(String message) {
        return "ERROR: " + message + NL;
    }
}
