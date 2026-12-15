package com.ospringerp.accounting.api;

import com.ospringerp.common.Money;
import java.time.LocalDate;

/**
 * One posting in an account's general ledger.
 *
 * @param balance running balance after this posting, on the account's normal side
 */
public record LedgerLine(LocalDate date, String entryId, String sourceDocumentId, String description,
                         Money debit, Money credit, Money balance) {
}
