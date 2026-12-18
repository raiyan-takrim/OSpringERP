package com.ospringerp.accounting.api;

/**
 * Thrown when an account code is not in the chart of accounts.
 * <p>
 * It extends {@link IllegalArgumentException}, so callers of the frozen {@code postJournalEntry} contract
 * ("IllegalArgumentException if an account code is unknown") are unaffected.
 */
public class AccountNotFoundException extends IllegalArgumentException {

    private final String accountCode;

    public AccountNotFoundException(String accountCode) {
        super("Unknown account code: " + accountCode);
        this.accountCode = accountCode;
    }

    public String accountCode() {
        return accountCode;
    }
}
