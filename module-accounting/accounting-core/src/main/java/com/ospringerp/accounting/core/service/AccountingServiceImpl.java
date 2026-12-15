package com.ospringerp.accounting.core.service;

import com.ospringerp.accounting.api.Account;
import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.accounting.api.JournalEntry;
import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.accounting.core.repository.AccountRepository;
import com.ospringerp.accounting.core.repository.JournalEntryRepository;
import com.ospringerp.common.IdGenerator;
import com.ospringerp.common.Money;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Accounting business logic. Plain Java: dependencies arrive through the constructor.
 * <p>
 * The journal is the single source of truth: account balances and every report are computed from the
 * posted {@link JournalEntry journal entries}, never stored separately.
 */
public class AccountingServiceImpl implements AccountingService {

    private static final String JOURNAL_PREFIX = "JE";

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
        return accounts.findAll().stream().map(a -> a.withBalance(balance(a, e -> true))).toList();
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
            if (accounts.findById(line.accountCode()).isEmpty()) {
                throw new IllegalArgumentException("Unknown account code: " + line.accountCode());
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
