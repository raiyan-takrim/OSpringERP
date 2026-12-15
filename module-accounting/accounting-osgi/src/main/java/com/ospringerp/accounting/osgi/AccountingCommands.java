package com.ospringerp.accounting.osgi;

import com.ospringerp.accounting.api.AccountNotFoundException;
import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.accounting.core.export.ReportExporter;
import com.ospringerp.accounting.core.view.AccountingInput;
import com.ospringerp.accounting.core.view.AccountingView;
import java.time.LocalDate;
import java.time.YearMonth;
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
            "journal", "entry", "ledger", "post",
            "trialbalance", "pl", "bs", "kpi",
            "periods", "close", "reopen", "export"};

    /** Source document id of journal entries typed in by the accountant (same as the Spring menu). */
    private static final String MANUAL_SOURCE = "MANUAL";

    private final AccountingService service;
    private final ReportExporter exporter;

    public AccountingCommands(AccountingService service, ReportExporter exporter) {
        this.service = service;
        this.exporter = exporter;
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

    // ------------------------------------------------------------------ UC-ACC-03

    /** {@code accounting:trialbalance} as of today. */
    public void trialbalance() {
        trialbalance("today");
    }

    /** {@code accounting:trialbalance 2026-11-30} */
    public void trialbalance(String asOf) {
        show(() -> AccountingView.trialBalance(service.trialBalance(AccountingInput.date(asOf, LocalDate.now()))));
    }

    /** {@code accounting:pl} profit and loss, year to date. */
    public void pl() {
        LocalDate today = LocalDate.now();
        pl(today.withDayOfYear(1).toString(), today.toString());
    }

    /** {@code accounting:pl 2026-11-01 2026-11-30} profit and loss for a date range. */
    public void pl(String from, String to) {
        LocalDate today = LocalDate.now();
        show(() -> AccountingView.profitAndLoss(service.profitAndLoss(
                AccountingInput.date(from, today.withDayOfYear(1)), AccountingInput.date(to, today))));
    }

    /** {@code accounting:bs} balance sheet as of today. */
    public void bs() {
        bs("today");
    }

    /** {@code accounting:bs 2026-11-30} */
    public void bs(String asOf) {
        show(() -> AccountingView.balanceSheet(service.balanceSheet(AccountingInput.date(asOf, LocalDate.now()))));
    }

    // ------------------------------------------------------------------ UC-ACC-04

    /** {@code accounting:kpi} KPI dashboard, year to date. */
    public void kpi() {
        LocalDate today = LocalDate.now();
        kpi(today.withDayOfYear(1).toString(), today.toString());
    }

    /** {@code accounting:kpi 2026-11-01 2026-11-30} KPI dashboard for a period. */
    public void kpi(String from, String to) {
        LocalDate today = LocalDate.now();
        show(() -> AccountingView.kpiDashboard(service.kpiDashboard(
                AccountingInput.date(from, today.withDayOfYear(1)), AccountingInput.date(to, today))));
    }

    // ------------------------------------------------------------------ UC-ACC-05

    /** {@code accounting:periods} closed periods. */
    public void periods() {
        show(() -> AccountingView.closedPeriods(service.listClosedPeriods()));
    }

    /** {@code accounting:close 2026-11} */
    public void close(String period) {
        show(() -> AccountingView.periodClosed(service.closePeriod(AccountingInput.month(period))));
    }

    /** {@code accounting:reopen 2026-11} */
    public void reopen(String period) {
        show(() -> {
            YearMonth month = AccountingInput.month(period);
            service.reopenPeriod(month);
            return AccountingView.periodReopened(month);
        });
    }

    // ------------------------------------------------------------------ UC-ACC-06

    /** {@code accounting:export pl pdf} report up to today (P&amp;L: year to date). */
    public void export(String report, String format) {
        export(report, format, "", "");
    }

    /** {@code accounting:export bs csv 2026-11-30} report as of a date (P&amp;L: 1 January to that date). */
    public void export(String report, String format, String asOf) {
        export(report, format, "", asOf);
    }

    /** {@code accounting:export pl csv 2026-11-01 2026-11-30} report for a date range. */
    public void export(String report, String format, String from, String to) {
        show(() -> AccountingView.exported(exporter.export(report, format, from, to)));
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
