package com.ospringerp.accounting.spring;

import com.ospringerp.accounting.api.AccountNotFoundException;
import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.accounting.core.export.ReportExporter;
import com.ospringerp.accounting.core.view.AccountingInput;
import com.ospringerp.accounting.core.view.AccountingView;
import com.ospringerp.common.console.ConsoleInput;
import com.ospringerp.common.console.ModuleMenu;
import java.io.PrintStream;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * Accounting sub-menu, collected automatically by the main menu. It only reads input and prints the strings
 * returned by {@link AccountingView}; the Gogo commands in accounting-osgi print exactly the same strings.
 */
@Component
public class AccountingMenu implements ModuleMenu {

    /** Source document id of journal entries typed in by the accountant. */
    private static final String MANUAL_SOURCE = "MANUAL";

    private final AccountingService service;
    private final ReportExporter exporter;

    public AccountingMenu(AccountingService service, ReportExporter exporter) {
        this.service = service;
        this.exporter = exporter;
    }

    @Override
    public int order() {
        return 5;
    }

    @Override
    public String title() {
        return "Accounting & Financial Reporting";
    }

    @Override
    public void open(ConsoleInput in, PrintStream out) {
        while (true) {
            out.println();
            out.println("--- " + title() + " ---");
            out.println(" Chart of accounts & taxes");
            out.println("  1. List accounts");
            out.println("  2. Add account");
            out.println("  3. Rename account");
            out.println("  4. Deactivate account");
            out.println("  5. Reactivate account");
            out.println("  6. List tax codes");
            out.println("  7. Add tax code");
            out.println("  8. Calculate tax");
            out.println(" Journal & ledger");
            out.println("  9. List journal entries");
            out.println(" 10. Show journal entry");
            out.println(" 11. Account ledger");
            out.println(" 12. Post manual journal entry");
            out.println(" Financial statements");
            out.println(" 13. Trial balance");
            out.println(" 14. Profit & loss");
            out.println(" 15. Balance sheet");
            out.println(" 16. KPI dashboard");
            out.println(" Period closing");
            out.println(" 17. List closed periods");
            out.println(" 18. Close period");
            out.println(" 19. Reopen period");
            out.println(" Export");
            out.println(" 20. Export report to CSV (Excel) / PDF");
            out.println("  0. Back");
            Integer choice = in.readInt("Choose: ");
            if (choice == null || choice == 0) {
                return;
            }
            switch (choice) {
                case 1 -> out.print(AccountingView.accounts(service.listAccounts()));
                case 2 -> addAccount(in, out);
                case 3 -> renameAccount(in, out);
                case 4 -> changeActive(in, out, false);
                case 5 -> changeActive(in, out, true);
                case 6 -> out.print(AccountingView.taxCodes(service.listTaxCodes()));
                case 7 -> addTaxCode(in, out);
                case 8 -> calculateTax(in, out);
                case 9 -> out.print(AccountingView.journal(service.listJournalEntries()));
                case 10 -> showEntry(in, out);
                case 11 -> ledger(in, out);
                case 12 -> postManualEntry(in, out);
                case 13 -> trialBalance(in, out);
                case 14 -> profitAndLoss(in, out);
                case 15 -> balanceSheet(in, out);
                case 16 -> kpiDashboard(in, out);
                case 17 -> out.print(AccountingView.closedPeriods(service.listClosedPeriods()));
                case 18 -> closePeriod(in, out, true);
                case 19 -> closePeriod(in, out, false);
                case 20 -> export(in, out);
                default -> out.println("Unknown option.");
            }
        }
    }

    // ------------------------------------------------------------------ UC-ACC-01

    private void addAccount(ConsoleInput in, PrintStream out) {
        String code = in.readRequired("Account code (4 digits, e.g. 6100): ");
        String type = code == null ? null : in.readRequired("Type (ASSET, LIABILITY, EQUITY, INCOME, EXPENSE): ");
        String name = type == null ? null : in.readRequired("Name: ");
        if (name != null) {
            show(out, () -> AccountingView.accountChanged("added",
                    service.addAccount(code, name, AccountingInput.accountType(type))));
        }
    }

    private void renameAccount(ConsoleInput in, PrintStream out) {
        String code = in.readRequired("Account code: ");
        String name = code == null ? null : in.readRequired("New name: ");
        if (name != null) {
            show(out, () -> AccountingView.accountChanged("renamed", service.renameAccount(code, name)));
        }
    }

    private void changeActive(ConsoleInput in, PrintStream out, boolean active) {
        String code = in.readRequired("Account code: ");
        if (code != null) {
            show(out, () -> active
                    ? AccountingView.accountChanged("reactivated", service.reactivateAccount(code))
                    : AccountingView.accountChanged("deactivated", service.deactivateAccount(code)));
        }
    }

    private void addTaxCode(ConsoleInput in, PrintStream out) {
        String code = in.readRequired("Tax code (e.g. ST-10): ");
        String rate = code == null ? null : in.readRequired("Rate % (e.g. 10): ");
        String description = rate == null ? null : in.readRequired("Description: ");
        if (description != null) {
            show(out, () -> AccountingView.taxCodeAdded(
                    service.addTaxCode(code, description, AccountingInput.percent(rate))));
        }
    }

    private void calculateTax(ConsoleInput in, PrintStream out) {
        String code = in.readRequired("Tax code (e.g. SST-10): ");
        String amount = code == null ? null : in.readRequired("Net amount (RM): ");
        if (amount != null) {
            show(out, () -> AccountingView.taxCalculation(service.calculateTax(code, AccountingInput.money(amount))));
        }
    }

    // ------------------------------------------------------------------ UC-ACC-02

    private void showEntry(ConsoleInput in, PrintStream out) {
        String id = in.readRequired("Entry id (e.g. JE-001): ");
        if (id != null) {
            show(out, () -> AccountingView.journalEntry(service.findJournalEntry(id)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown journal entry: " + id)),
                    service.listAccounts()));
        }
    }

    private void ledger(ConsoleInput in, PrintStream out) {
        String code = in.readRequired("Account code: ");
        if (code != null) {
            show(out, () -> AccountingView.ledger(service.findAccount(code)
                    .orElseThrow(() -> new AccountNotFoundException(code)), service.ledger(code)));
        }
    }

    private void postManualEntry(ConsoleInput in, PrintStream out) {
        String date = in.readLine("Date (yyyy-mm-dd, blank = today): ");
        String description = date == null ? null : in.readRequired("Description: ");
        if (description == null) {
            return;
        }
        out.println("Enter lines as code:D|C:amount (e.g. 6000:D:150), blank line to finish.");
        List<String> lines = new ArrayList<>();
        while (true) {
            String line = in.readLine("Line " + (lines.size() + 1) + ": ");
            if (line == null) {
                return;
            }
            if (line.isEmpty()) {
                break;
            }
            lines.add(line);
        }
        show(out, () -> AccountingView.posted(service.postJournalEntry(MANUAL_SOURCE,
                AccountingInput.date(date, LocalDate.now()), description,
                lines.stream().map(AccountingInput::journalLine).toList()), service.listAccounts()));
    }

    // ------------------------------------------------------------------ UC-ACC-03

    private void trialBalance(ConsoleInput in, PrintStream out) {
        String asOf = in.readLine("As of (yyyy-mm-dd, blank = today): ");
        if (asOf != null) {
            show(out, () -> AccountingView.trialBalance(
                    service.trialBalance(AccountingInput.date(asOf, LocalDate.now()))));
        }
    }

    private void profitAndLoss(ConsoleInput in, PrintStream out) {
        LocalDate today = LocalDate.now();
        String from = in.readLine("From (yyyy-mm-dd, blank = 1 January this year): ");
        String to = from == null ? null : in.readLine("To (yyyy-mm-dd, blank = today): ");
        if (to != null) {
            show(out, () -> AccountingView.profitAndLoss(service.profitAndLoss(
                    AccountingInput.date(from, today.withDayOfYear(1)), AccountingInput.date(to, today))));
        }
    }

    private void balanceSheet(ConsoleInput in, PrintStream out) {
        String asOf = in.readLine("As of (yyyy-mm-dd, blank = today): ");
        if (asOf != null) {
            show(out, () -> AccountingView.balanceSheet(
                    service.balanceSheet(AccountingInput.date(asOf, LocalDate.now()))));
        }
    }

    // ------------------------------------------------------------------ UC-ACC-04

    private void kpiDashboard(ConsoleInput in, PrintStream out) {
        LocalDate today = LocalDate.now();
        String from = in.readLine("From (yyyy-mm-dd, blank = 1 January this year): ");
        String to = from == null ? null : in.readLine("To (yyyy-mm-dd, blank = today): ");
        if (to != null) {
            show(out, () -> AccountingView.kpiDashboard(service.kpiDashboard(
                    AccountingInput.date(from, today.withDayOfYear(1)), AccountingInput.date(to, today))));
        }
    }

    // ------------------------------------------------------------------ UC-ACC-05

    private void closePeriod(ConsoleInput in, PrintStream out, boolean close) {
        String period = in.readRequired("Period (yyyy-mm, e.g. 2026-11): ");
        if (period != null) {
            show(out, () -> {
                YearMonth month = AccountingInput.month(period);
                if (close) {
                    return AccountingView.periodClosed(service.closePeriod(month));
                }
                service.reopenPeriod(month);
                return AccountingView.periodReopened(month);
            });
        }
    }

    // ------------------------------------------------------------------ UC-ACC-06

    private void export(ConsoleInput in, PrintStream out) {
        String report = in.readRequired("Report (tb = trial balance, pl = profit & loss, bs = balance sheet): ");
        String format = report == null ? null : in.readRequired("Format (csv = Excel, pdf): ");
        String from = format == null ? null : in.readLine("From (yyyy-mm-dd, P&L only, blank = 1 January): ");
        String to = from == null ? null : in.readLine("To / as of (yyyy-mm-dd, blank = today): ");
        if (to != null) {
            show(out, () -> AccountingView.exported(exporter.export(report, format, from, to)));
        }
    }

    // ------------------------------------------------------------------ helpers

    /** Prints the view output, or the view's error line if the input or a business rule is rejected. */
    private static void show(PrintStream out, Supplier<String> action) {
        try {
            out.print(action.get());
        } catch (RuntimeException e) {
            out.print(AccountingView.error(e.getMessage()));
        }
    }
}
