package com.ospringerp.accounting.core.service;

import com.ospringerp.accounting.api.Account;
import com.ospringerp.accounting.api.AccountNotFoundException;
import com.ospringerp.accounting.api.AccountType;
import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.accounting.api.JournalEntry;
import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.accounting.api.StandardAccounts;
import com.ospringerp.accounting.core.repository.AccountRepository;
import com.ospringerp.accounting.core.repository.JournalEntryRepository;
import com.ospringerp.common.IdGenerator;
import com.ospringerp.common.Money;
import java.time.Clock;
import java.time.LocalDate;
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
    /** Invoicing posts to these codes, so they must always exist and stay active. */
    private static final Set<String> STANDARD_ACCOUNTS = Set.of(StandardAccounts.CASH_AT_BANK,
            StandardAccounts.ACCOUNTS_RECEIVABLE, StandardAccounts.ACCOUNTS_PAYABLE,
            StandardAccounts.SALES_REVENUE, StandardAccounts.PURCHASES);

    private final AccountRepository accounts;
    private final JournalEntryRepository journalEntries;
    private final Clock clock;
    private final IdGenerator journalEntryIds;

    public AccountingServiceImpl(AccountRepository accounts, JournalEntryRepository journalEntries) {
        this(accounts, journalEntries, Clock.systemDefaultZone());
    }

    /** @param clock gives "today" (tests pass a fixed clock) */
    public AccountingServiceImpl(AccountRepository accounts, JournalEntryRepository journalEntries, Clock clock) {
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.journalEntries = Objects.requireNonNull(journalEntries, "journalEntries");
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

    // ------------------------------------------------------------------ helpers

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
