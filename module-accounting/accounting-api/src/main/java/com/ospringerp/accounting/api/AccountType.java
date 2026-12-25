package com.ospringerp.accounting.api;

/**
 * The five account classes of double-entry bookkeeping.
 * <p>
 * Each type has a <b>normal balance side</b>: assets and expenses grow with debits, liabilities, equity and
 * income grow with credits. Balances are always shown on the normal side, so a positive balance is the usual case.
 * The first digit of an account code shows its type: 1 asset, 2 liability, 3 equity, 4 income, 5-9 expense.
 */
public enum AccountType {

    ASSET("Asset", true),
    LIABILITY("Liability", false),
    EQUITY("Equity", false),
    INCOME("Income", false),
    EXPENSE("Expense", true);

    private final String label;
    private final boolean debitNormal;

    AccountType(String label, boolean debitNormal) {
        this.label = label;
        this.debitNormal = debitNormal;
    }

    /** {@code true} for ASSET and EXPENSE (a debit increases the balance). */
    public boolean debitNormal() {
        return debitNormal;
    }

    /** Income and expense accounts go to the profit &amp; loss statement; the others to the balance sheet. */
    public boolean profitAndLoss() {
        return this == INCOME || this == EXPENSE;
    }

    @Override
    public String toString() {
        return label;
    }
}
