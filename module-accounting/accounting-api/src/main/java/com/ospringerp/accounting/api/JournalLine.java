package com.ospringerp.accounting.api;

import com.ospringerp.common.Money;

/**
 * One line of a journal entry: exactly one of debit / credit is non-zero.
 * <p>
 * Part of the frozen Accounting contract.
 *
 * @param accountCode chart-of-accounts code, e.g. "1100" (Accounts Receivable)
 */
public record JournalLine(String accountCode, Money debit, Money credit) {

    public static JournalLine debit(String accountCode, Money amount) {
        return new JournalLine(accountCode, amount, Money.ZERO);
    }

    public static JournalLine credit(String accountCode, Money amount) {
        return new JournalLine(accountCode, Money.ZERO, amount);
    }
}
