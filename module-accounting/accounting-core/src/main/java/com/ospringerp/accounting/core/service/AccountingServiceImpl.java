package com.ospringerp.accounting.core.service;

import com.ospringerp.accounting.api.Account;
import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.accounting.api.JournalEntry;
import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.accounting.core.repository.AccountRepository;
import com.ospringerp.accounting.core.repository.JournalEntryRepository;
import com.ospringerp.common.IdGenerator;
import com.ospringerp.common.Money;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Accounting business logic. Plain Java: dependencies arrive through the constructor.
 * {@link #postJournalEntry} is a working REFERENCE implementation of the frozen contract, so Invoicing
 * can integrate today; the owner extends it (e.g. update balances, reject closed periods).
 */
public class AccountingServiceImpl implements AccountingService {

    private final AccountRepository accounts;
    private final JournalEntryRepository journalEntries;
    private final IdGenerator journalEntryIds;

    public AccountingServiceImpl(AccountRepository accounts, JournalEntryRepository journalEntries) {
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.journalEntries = Objects.requireNonNull(journalEntries, "journalEntries");
        this.journalEntryIds = new IdGenerator("JE", journalEntries.findAll().size());
    }

    @Override
    public List<Account> listAccounts() {
        return accounts.findAll();
    }

    @Override
    public synchronized JournalEntry postJournalEntry(String sourceDocumentId, LocalDate date, String description,
                                                      List<JournalLine> lines) {
        if (lines == null || lines.size() < 2) {
            throw new IllegalArgumentException("A journal entry needs at least 2 lines");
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
        // TODO (owner): reject dates in closed periods; update account balances / build statements from entries
        return journalEntries.save(new JournalEntry(journalEntryIds.next(), date, sourceDocumentId, description, lines));
    }
}
