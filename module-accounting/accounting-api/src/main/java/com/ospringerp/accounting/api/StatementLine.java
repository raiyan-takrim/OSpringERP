package com.ospringerp.accounting.api;

import com.ospringerp.common.Money;

/**
 * One line of a financial statement.
 *
 * @param accountCode empty for computed lines such as "Net profit to date"
 * @param amount      on the account's normal side (negative if the account is on the unusual side)
 */
public record StatementLine(String accountCode, String accountName, Money amount) {
}
