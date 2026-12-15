package com.ospringerp.accounting.api;

import com.ospringerp.common.Money;

/** One account in the trial balance: its net balance in the debit OR the credit column. */
public record TrialBalanceLine(String accountCode, String accountName, AccountType type, Money debit, Money credit) {
}
