package com.ospringerp.accounting.osgi;

import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.accounting.core.view.AccountingInput;
import com.ospringerp.accounting.core.view.AccountingView;
import java.util.function.Supplier;

/**
 * Gogo shell commands, scope {@code accounting}. Each public method is one command; arguments with spaces
 * are quoted, e.g. {@code accounting:addaccount 6100 expense "Utilities Expense"}.
 * Output comes from the shared {@link AccountingView}, identical to the Spring menu.
 */
public class AccountingCommands {

    /** Command names registered as {@code osgi.command.function} by the activator. */
    static final String[] FUNCTIONS = {
            "list", "addaccount", "rename", "deactivate", "reactivate", "taxes", "addtax", "tax"};

    private final AccountingService service;

    public AccountingCommands(AccountingService service) {
        this.service = service;
    }

    // ------------------------------------------------------------------ UC-ACC-01

    /** {@code accounting:list} chart of accounts with balances. */
    public void list() {
        show(() -> AccountingView.accounts(service.listAccounts()));
    }

    /** {@code accounting:addaccount 6100 expense "Utilities Expense"} */
    public void addaccount(String code, String type, String name) {
        show(() -> AccountingView.accountChanged("added",
                service.addAccount(code, name, AccountingInput.accountType(type))));
    }

    /** {@code accounting:rename 1000 "Maybank Current Account"} */
    public void rename(String code, String newName) {
        show(() -> AccountingView.accountChanged("renamed", service.renameAccount(code, newName)));
    }

    /** {@code accounting:deactivate 6100} */
    public void deactivate(String code) {
        show(() -> AccountingView.accountChanged("deactivated", service.deactivateAccount(code)));
    }

    /** {@code accounting:reactivate 6100} */
    public void reactivate(String code) {
        show(() -> AccountingView.accountChanged("reactivated", service.reactivateAccount(code)));
    }

    /** {@code accounting:taxes} */
    public void taxes() {
        show(() -> AccountingView.taxCodes(service.listTaxCodes()));
    }

    /** {@code accounting:addtax ST-10 10 "Service tax 10%"} */
    public void addtax(String code, String ratePercent, String description) {
        show(() -> AccountingView.taxCodeAdded(
                service.addTaxCode(code, description, AccountingInput.percent(ratePercent))));
    }

    /** {@code accounting:tax SST-10 1250.00} */
    public void tax(String code, String netAmount) {
        show(() -> AccountingView.taxCalculation(service.calculateTax(code, AccountingInput.money(netAmount))));
    }

    // ------------------------------------------------------------------ helpers

    private static void show(Supplier<String> action) {
        try {
            System.out.print(action.get());
        } catch (RuntimeException e) {
            System.out.print(AccountingView.error(e.getMessage()));
        }
    }
}
