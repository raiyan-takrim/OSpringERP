package com.ospringerp.accounting.api;

/**
 * Account codes other modules may post to. Contract: these codes always exist in the chart of accounts.
 * <pre>
 * Customer invoice validated : Dr ACCOUNTS_RECEIVABLE   Cr SALES_REVENUE
 * Customer payment received  : Dr CASH_AT_BANK          Cr ACCOUNTS_RECEIVABLE
 * Vendor bill validated      : Dr PURCHASES             Cr ACCOUNTS_PAYABLE
 * Vendor bill paid           : Dr ACCOUNTS_PAYABLE      Cr CASH_AT_BANK
 * </pre>
 */
public final class StandardAccounts {

    public static final String CASH_AT_BANK = "1000";
    public static final String ACCOUNTS_RECEIVABLE = "1100";
    public static final String ACCOUNTS_PAYABLE = "2000";
    public static final String SALES_REVENUE = "4000";
    public static final String PURCHASES = "5000";

    private StandardAccounts() {
    }
}
