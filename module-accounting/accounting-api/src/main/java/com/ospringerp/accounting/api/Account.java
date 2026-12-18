package com.ospringerp.accounting.api;

import com.ospringerp.common.Money;
import java.util.Objects;

/**
 * An account in the chart of accounts.
 *
 * @param id      account code, e.g. "1100" (Accounts Receivable)
 * @param type    account class; decides the normal balance side and the statement it appears in
 * @param balance balance on the account's normal side (see {@link AccountType#debitNormal()})
 * @param active  inactive accounts are kept for history but accept no new postings
 */
public record Account(String id, String name, AccountType type, Money balance, boolean active) {

    public Account {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(balance, "balance");
    }

    /** A new, active account with a zero balance. */
    public static Account of(String id, String name, AccountType type) {
        return new Account(id, name, type, Money.ZERO, true);
    }

    public Account withBalance(Money newBalance) {
        return new Account(id, name, type, newBalance, active);
    }

    public Account withName(String newName) {
        return new Account(id, newName, type, balance, active);
    }

    public Account withActive(boolean newActive) {
        return new Account(id, name, type, balance, newActive);
    }
}
