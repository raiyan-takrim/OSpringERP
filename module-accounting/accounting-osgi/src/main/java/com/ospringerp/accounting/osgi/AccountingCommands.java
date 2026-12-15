package com.ospringerp.accounting.osgi;

import com.ospringerp.accounting.api.AccountNotFoundException;
import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.accounting.core.view.AccountingInput;
import com.ospringerp.accounting.core.view.AccountingView;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.function.Supplier;

/**
 * Gogo shell commands, scope {@code accounting}. Each public method is one command; arguments with spaces
 * are quoted, e.g. {@code accounting:addaccount 6100 expense "Utilities Expense"}.
 * Output comes from the shared {@link AccountingView}, identical to the Spring menu.
 */
public class AccountingCommands {

    /** Command names registered as {@code osgi.command.function} by the activator. */
    static final String[] FUNCTIONS = {
            "list", "addaccount", "rename", "deactivate", "reactivate", "taxes", "addtax", "tax",
            "journal", "entry", "ledger", "post"};

    /** Source document id of journal entries typed in by the accountant (same as the Spring menu). */
    private static final String MANUAL_SOURCE = "MANUAL";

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

    // ------------------------------------------------------------------ UC-ACC-02

    /** {@code accounting:journal} all posted journal entries. */
    public void journal() {
        show(() -> AccountingView.journal(service.listJournalEntries()));
    }

    /** {@code accounting:entry JE-001} one entry with its lines. */
    public void entry(String entryId) {
        show(() -> AccountingView.journalEntry(service.findJournalEntry(entryId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown journal entry: " + entryId)),
                service.listAccounts()));
    }

    /** {@code accounting:ledger 1000} postings of one account with a running balance. */
    public void ledger(String accountCode) {
        show(() -> AccountingView.ledger(service.findAccount(accountCode)
                .orElseThrow(() -> new AccountNotFoundException(accountCode)), service.ledger(accountCode)));
    }

    /** {@code accounting:post today "Electricity, December" 6100:D:120 1000:C:120} manual journal entry. */
    public void post(String date, String description, String... lines) {
        show(() -> AccountingView.posted(service.postJournalEntry(MANUAL_SOURCE,
                AccountingInput.date(date, LocalDate.now()), description,
                Arrays.stream(lines).map(AccountingInput::journalLine).toList()), service.listAccounts()));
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
