package com.ospringerp.accounting.core.service;

import com.ospringerp.accounting.api.Account;
import com.ospringerp.accounting.api.AccountNotFoundException;
import com.ospringerp.accounting.api.AccountType;
import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.accounting.api.BalanceSheet;
import com.ospringerp.accounting.api.ClosedPeriod;
import com.ospringerp.accounting.api.JournalEntry;
import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.accounting.api.KpiDashboard;
import com.ospringerp.accounting.api.LedgerLine;
import com.ospringerp.accounting.api.PeriodClosedException;
import com.ospringerp.accounting.api.ProfitAndLoss;
import com.ospringerp.accounting.api.StandardAccounts;
import com.ospringerp.accounting.api.StatementLine;
import com.ospringerp.accounting.api.TaxCalculation;
import com.ospringerp.accounting.api.TaxCode;
import com.ospringerp.accounting.api.TrialBalance;
import com.ospringerp.accounting.api.TrialBalanceLine;
import com.ospringerp.accounting.core.repository.AccountRepository;
import com.ospringerp.accounting.core.repository.ClosedPeriodRepository;
import com.ospringerp.accounting.core.repository.JournalEntryRepository;
import com.ospringerp.accounting.core.repository.TaxCodeRepository;
import com.ospringerp.common.IdGenerator;
import com.ospringerp.common.Money;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * Accounting business logic. Plain Java: dependencies arrive through the constructor.
 * <p>
 * The journal is the single source of truth: account balances and every report are computed from the
 * posted {@link JournalEntry journal entries}, never stored separately.
 */
public class AccountingServiceImpl implements AccountingService {

    private static final String JOURNAL_PREFIX = "JE";
    private static final Pattern ACCOUNT_CODE = Pattern.compile("\\d{4}");
    private static final Pattern TAX_CODE = Pattern.compile("[A-Z0-9-]{2,12}");
    private static final BigDecimal HUNDRED_PERCENT = BigDecimal.valueOf(100);
    static final String NET_PROFIT_TO_DATE = "Net profit to date (not yet closed)";
    /** Invoicing posts to these codes, so they must always exist and stay active. */
    private static final Set<String> STANDARD_ACCOUNTS = Set.of(StandardAccounts.CASH_AT_BANK,
            StandardAccounts.ACCOUNTS_RECEIVABLE, StandardAccounts.ACCOUNTS_PAYABLE,
            StandardAccounts.SALES_REVENUE, StandardAccounts.PURCHASES);

    private final AccountRepository accounts;
    private final JournalEntryRepository journalEntries;
    private final TaxCodeRepository taxCodes;
    private final ClosedPeriodRepository closedPeriods;
    private final Clock clock;
    private final IdGenerator journalEntryIds;

    public AccountingServiceImpl(AccountRepository accounts, JournalEntryRepository journalEntries,
                                 TaxCodeRepository taxCodes, ClosedPeriodRepository closedPeriods) {
        this(accounts, journalEntries, taxCodes, closedPeriods, Clock.systemDefaultZone());
    }

    /** @param clock gives "today" (tests pass a fixed clock) */
    public AccountingServiceImpl(AccountRepository accounts, JournalEntryRepository journalEntries,
                                 TaxCodeRepository taxCodes, ClosedPeriodRepository closedPeriods, Clock clock) {
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.journalEntries = Objects.requireNonNull(journalEntries, "journalEntries");
        this.taxCodes = Objects.requireNonNull(taxCodes, "taxCodes");
        this.closedPeriods = Objects.requireNonNull(closedPeriods, "closedPeriods");
        this.clock = Objects.requireNonNull(clock, "clock");
        int lastUsed = (int) journalEntries.findAll().stream()
                .filter(e -> e.id().startsWith(JOURNAL_PREFIX + "-")).count();
        this.journalEntryIds = new IdGenerator(JOURNAL_PREFIX, lastUsed);
    }

    // ------------------------------------------------------------------ chart of accounts

    @Override
    public List<Account> listAccounts() {
        return accounts.findAll().stream().map(this::withCurrentBalance).toList();
    }

    @Override
    public Optional<Account> findAccount(String code) {
        return accounts.findById(code).map(this::withCurrentBalance);
    }

    @Override
    public synchronized Account addAccount(String code, String name, AccountType type) {
        if (type == null) {
            throw new IllegalArgumentException("Account type is required");
        }
        if (code == null || !ACCOUNT_CODE.matcher(code).matches()) {
            throw new IllegalArgumentException("Account code must be 4 digits, e.g. 6100: " + code);
        }
        AccountType expected = typeForCode(code);
        if (expected != type) {
            String range = expected == null ? "Account codes cannot start with 0"
                    : "Account code " + code + " is in the " + expected + " range, not " + type;
            throw new IllegalArgumentException(range + " (1 asset, 2 liability, 3 equity, 4 income, 5-9 expense)");
        }
        if (accounts.findById(code).isPresent()) {
            throw new IllegalArgumentException("Account code already exists: " + code);
        }
        return accounts.save(Account.of(code, requireName(name), type));
    }

    @Override
    public synchronized Account renameAccount(String code, String newName) {
        Account account = requireAccount(code);
        return withCurrentBalance(accounts.save(account.withName(requireName(newName))));
    }

    @Override
    public synchronized Account deactivateAccount(String code) {
        Account account = withCurrentBalance(requireAccount(code));
        if (STANDARD_ACCOUNTS.contains(code)) {
            throw new IllegalStateException("Account " + code + " is a standard account used by Invoicing"
                    + " and cannot be deactivated");
        }
        if (!account.active()) {
            throw new IllegalStateException("Account " + code + " is already inactive");
        }
        if (!account.balance().equals(Money.ZERO)) {
            throw new IllegalStateException("Account " + code + " still has a balance of " + account.balance()
                    + "; move it to another account first");
        }
        return accounts.save(account.withActive(false));
    }

    @Override
    public synchronized Account reactivateAccount(String code) {
        Account account = requireAccount(code);
        if (account.active()) {
            throw new IllegalStateException("Account " + code + " is already active");
        }
        return withCurrentBalance(accounts.save(account.withActive(true)));
    }

    // ------------------------------------------------------------------ tax codes

    @Override
    public List<TaxCode> listTaxCodes() {
        return taxCodes.findAll();
    }

    @Override
    public synchronized TaxCode addTaxCode(String code, String description, BigDecimal ratePercent) {
        if (code == null || !TAX_CODE.matcher(code).matches()) {
            throw new IllegalArgumentException(
                    "Tax code must be 2-12 capital letters, digits or '-', e.g. SST-10: " + code);
        }
        if (taxCodes.findByCode(code).isPresent()) {
            throw new IllegalArgumentException("Tax code already exists: " + code);
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Tax code description is required");
        }
        if (ratePercent == null || ratePercent.signum() < 0 || ratePercent.compareTo(HUNDRED_PERCENT) > 0
                || ratePercent.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Tax rate must be between 0 and 100 with at most 2 decimals: "
                    + ratePercent);
        }
        return taxCodes.save(new TaxCode(code, description.trim(), ratePercent.setScale(2, RoundingMode.UNNECESSARY)));
    }

    @Override
    public TaxCalculation calculateTax(String taxCode, Money netAmount) {
        TaxCode tax = taxCodes.findByCode(taxCode)
                .orElseThrow(() -> new IllegalArgumentException("Unknown tax code: " + taxCode));
        if (netAmount == null || netAmount.isNegative()) {
            throw new IllegalArgumentException("Net amount must be zero or more: " + netAmount);
        }
        Money taxAmount = new Money(netAmount.amount().multiply(tax.ratePercent())
                .divide(HUNDRED_PERCENT, 2, RoundingMode.HALF_UP));
        return new TaxCalculation(tax, netAmount, taxAmount, netAmount.plus(taxAmount));
    }

    // ------------------------------------------------------------------ journal entries

    @Override
    public synchronized JournalEntry postJournalEntry(String sourceDocumentId, LocalDate date, String description,
                                                      List<JournalLine> lines) {
        if (lines == null || lines.size() < 2) {
            throw new IllegalArgumentException("A journal entry needs at least 2 lines");
        }
        if (date == null) {
            throw new IllegalArgumentException("A journal entry needs a date");
        }
        if (closedPeriods.findByPeriod(YearMonth.from(date)).isPresent()) {
            throw new PeriodClosedException(YearMonth.from(date), date);
        }
        Money debits = Money.ZERO;
        Money credits = Money.ZERO;
        for (JournalLine line : lines) {
            boolean debit = line.debit().compareTo(Money.ZERO) > 0;
            boolean credit = line.credit().compareTo(Money.ZERO) > 0;
            if (debit == credit || line.debit().isNegative() || line.credit().isNegative()) {
                throw new IllegalArgumentException("Each line needs exactly one positive side (debit or credit): " + line);
            }
            if (!requireAccount(line.accountCode()).active()) {
                throw new IllegalArgumentException("Account " + line.accountCode() + " is inactive");
            }
            debits = debits.plus(line.debit());
            credits = credits.plus(line.credit());
        }
        if (!debits.equals(credits)) {
            throw new IllegalArgumentException("Entry is not balanced: debits " + debits + ", credits " + credits);
        }
        return journalEntries.save(new JournalEntry(journalEntryIds.next(), date, sourceDocumentId, description, lines));
    }

    @Override
    public List<JournalEntry> listJournalEntries() {
        return journalEntries.findAll();
    }

    @Override
    public Optional<JournalEntry> findJournalEntry(String entryId) {
        return journalEntries.findById(entryId);
    }

    @Override
    public List<LedgerLine> ledger(String accountCode) {
        Account account = requireAccount(accountCode);
        List<JournalEntry> entries = journalEntries.findAll().stream()
                .sorted(Comparator.comparing(JournalEntry::date).thenComparing(JournalEntry::id))
                .toList();
        List<LedgerLine> ledger = new ArrayList<>();
        Money running = Money.ZERO;
        for (JournalEntry entry : entries) {
            for (JournalLine line : entry.lines()) {
                if (line.accountCode().equals(accountCode)) {
                    Money change = line.debit().minus(line.credit());
                    running = account.type().debitNormal() ? running.plus(change) : running.minus(change);
                    ledger.add(new LedgerLine(entry.date(), entry.id(), entry.sourceDocumentId(),
                            entry.description(), line.debit(), line.credit(), running));
                }
            }
        }
        return ledger;
    }

    // ------------------------------------------------------------------ financial statements

    @Override
    public TrialBalance trialBalance(LocalDate asOf) {
        requireDate(asOf, "As-of date");
        List<TrialBalanceLine> lines = new ArrayList<>();
        Money totalDebit = Money.ZERO;
        Money totalCredit = Money.ZERO;
        for (Account account : accounts.findAll()) {
            Money balance = balance(account, onOrBefore(asOf));
            if (balance.equals(Money.ZERO)) {
                continue;
            }
            // a positive balance sits on the normal side; a negative one on the opposite side
            boolean debitColumn = account.type().debitNormal() != balance.isNegative();
            Money amount = balance.isNegative() ? Money.ZERO.minus(balance) : balance;
            Money debit = debitColumn ? amount : Money.ZERO;
            Money credit = debitColumn ? Money.ZERO : amount;
            lines.add(new TrialBalanceLine(account.id(), account.name(), account.type(), debit, credit));
            totalDebit = totalDebit.plus(debit);
            totalCredit = totalCredit.plus(credit);
        }
        return new TrialBalance(asOf, lines, totalDebit, totalCredit);
    }

    @Override
    public ProfitAndLoss profitAndLoss(LocalDate from, LocalDate to) {
        requireDate(from, "From date");
        requireDate(to, "To date");
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("From date " + from + " is after to date " + to);
        }
        Predicate<JournalEntry> inRange = e -> !e.date().isBefore(from) && !e.date().isAfter(to);
        List<StatementLine> income = statementLines(AccountType.INCOME, inRange);
        List<StatementLine> expenses = statementLines(AccountType.EXPENSE, inRange);
        Money totalIncome = total(income);
        Money totalExpenses = total(expenses);
        return new ProfitAndLoss(from, to, income, expenses, totalIncome, totalExpenses,
                totalIncome.minus(totalExpenses));
    }

    @Override
    public BalanceSheet balanceSheet(LocalDate asOf) {
        requireDate(asOf, "As-of date");
        Predicate<JournalEntry> upToDate = onOrBefore(asOf);
        List<StatementLine> assets = statementLines(AccountType.ASSET, upToDate);
        List<StatementLine> liabilities = statementLines(AccountType.LIABILITY, upToDate);
        List<StatementLine> equity = new ArrayList<>(statementLines(AccountType.EQUITY, upToDate));
        Money profitToDate = total(statementLines(AccountType.INCOME, upToDate))
                .minus(total(statementLines(AccountType.EXPENSE, upToDate)));
        if (!profitToDate.equals(Money.ZERO)) {
            equity.add(new StatementLine("", NET_PROFIT_TO_DATE, profitToDate));
        }
        return new BalanceSheet(asOf, assets, liabilities, equity, total(assets), total(liabilities), total(equity));
    }

    // ------------------------------------------------------------------ KPI dashboard

    @Override
    public KpiDashboard kpiDashboard(LocalDate from, LocalDate to) {
        ProfitAndLoss pl = profitAndLoss(from, to); // validates the dates
        Predicate<JournalEntry> upToDate = onOrBefore(to);
        Money cash = balance(requireAccount(StandardAccounts.CASH_AT_BANK), upToDate);
        Money receivables = balance(requireAccount(StandardAccounts.ACCOUNTS_RECEIVABLE), upToDate);
        Money payables = balance(requireAccount(StandardAccounts.ACCOUNTS_PAYABLE), upToDate);
        Money currentAssets = total(statementLines(AccountType.ASSET, upToDate));
        Money currentLiabilities = total(statementLines(AccountType.LIABILITY, upToDate));
        BigDecimal netMargin = pl.totalIncome().equals(Money.ZERO) ? null
                : pl.netProfit().amount().multiply(HUNDRED_PERCENT)
                        .divide(pl.totalIncome().amount(), 2, RoundingMode.HALF_UP);
        BigDecimal currentRatio = currentLiabilities.compareTo(Money.ZERO) <= 0 ? null
                : currentAssets.amount().divide(currentLiabilities.amount(), 2, RoundingMode.HALF_UP);
        int entries = (int) journalEntries.findAll().stream()
                .filter(e -> !e.date().isBefore(from) && !e.date().isAfter(to)).count();

        List<String> alerts = new ArrayList<>();
        if (pl.netProfit().isNegative()) {
            alerts.add("Net loss of " + Money.ZERO.minus(pl.netProfit()) + " for the period");
        }
        if (currentRatio != null && currentRatio.compareTo(BigDecimal.ONE) < 0) {
            alerts.add("Current ratio " + currentRatio + " is below 1.00: current liabilities exceed current assets");
        }
        if (cash.compareTo(payables) < 0) {
            alerts.add("Cash " + cash + " does not cover accounts payable " + payables);
        }
        if (pl.totalIncome().compareTo(Money.ZERO) > 0
                && receivables.amount().multiply(BigDecimal.valueOf(2)).compareTo(pl.totalIncome().amount()) > 0) {
            alerts.add("Receivables " + receivables + " exceed 50% of the period's revenue: chase customer payments");
        }
        return new KpiDashboard(from, to, pl.totalIncome(), pl.totalExpenses(), pl.netProfit(), netMargin,
                cash, receivables, payables, currentAssets, currentLiabilities, currentRatio,
                currentAssets.minus(currentLiabilities), entries, alerts);
    }

    // ------------------------------------------------------------------ period closing

    @Override
    public List<ClosedPeriod> listClosedPeriods() {
        return closedPeriods.findAll();
    }

    @Override
    public synchronized ClosedPeriod closePeriod(YearMonth period) {
        if (period == null) {
            throw new IllegalArgumentException("Period is required");
        }
        LocalDate today = LocalDate.now(clock);
        if (!period.isBefore(YearMonth.from(today))) {
            throw new IllegalStateException("Period " + period + " has not ended yet: only past months can be closed");
        }
        if (closedPeriods.findByPeriod(period).isPresent()) {
            throw new IllegalStateException("Period " + period + " is already closed");
        }
        return closedPeriods.save(new ClosedPeriod(period, today));
    }

    @Override
    public synchronized void reopenPeriod(YearMonth period) {
        if (period == null) {
            throw new IllegalArgumentException("Period is required");
        }
        if (closedPeriods.findByPeriod(period).isEmpty()) {
            throw new IllegalStateException("Period " + period + " is not closed");
        }
        closedPeriods.findAll().stream().map(ClosedPeriod::period).filter(p -> p.isAfter(period)).reduce((a, b) -> b)
                .ifPresent(latest -> {
                    throw new IllegalStateException("A later period (" + latest + ") is closed: reopen it first");
                });
        closedPeriods.delete(period);
    }

    // ------------------------------------------------------------------ helpers

    private static Predicate<JournalEntry> onOrBefore(LocalDate date) {
        return e -> !e.date().isAfter(date);
    }

    private static void requireDate(LocalDate date, String what) {
        if (date == null) {
            throw new IllegalArgumentException(what + " is required");
        }
    }

    /** Non-zero balances of all accounts of one type, over the entries accepted by {@code filter}. */
    private List<StatementLine> statementLines(AccountType type, Predicate<JournalEntry> filter) {
        List<StatementLine> lines = new ArrayList<>();
        for (Account account : accounts.findAll()) {
            if (account.type() == type) {
                Money balance = balance(account, filter);
                if (!balance.equals(Money.ZERO)) {
                    lines.add(new StatementLine(account.id(), account.name(), balance));
                }
            }
        }
        return lines;
    }

    private static Money total(List<StatementLine> lines) {
        return lines.stream().map(StatementLine::amount).reduce(Money.ZERO, Money::plus);
    }

    private Account requireAccount(String code) {
        return accounts.findById(code).orElseThrow(() -> new AccountNotFoundException(code));
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Account name is required");
        }
        return name.trim();
    }

    /** The type implied by the first digit of a 4-digit code. */
    private static AccountType typeForCode(String code) {
        return switch (code.charAt(0)) {
            case '1' -> AccountType.ASSET;
            case '2' -> AccountType.LIABILITY;
            case '3' -> AccountType.EQUITY;
            case '4' -> AccountType.INCOME;
            case '0' -> null;
            default -> AccountType.EXPENSE;
        };
    }

    private Account withCurrentBalance(Account account) {
        return account.withBalance(balance(account, e -> true));
    }

    /** Balance of {@code account} on its normal side, over the entries accepted by {@code filter}. */
    private Money balance(Account account, Predicate<JournalEntry> filter) {
        Money net = Money.ZERO; // debits minus credits
        for (JournalEntry entry : journalEntries.findAll()) {
            if (!filter.test(entry)) {
                continue;
            }
            for (JournalLine line : entry.lines()) {
                if (line.accountCode().equals(account.id())) {
                    net = net.plus(line.debit()).minus(line.credit());
                }
            }
        }
        return account.type().debitNormal() ? net : Money.ZERO.minus(net);
    }
}
