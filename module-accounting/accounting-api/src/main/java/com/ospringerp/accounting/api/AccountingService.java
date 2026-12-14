package com.ospringerp.accounting.api;

import java.time.LocalDate;
import java.util.List;

/**
 * Accounting &amp; Financial Reporting - public service contract.
 * <p>
 * <b>FROZEN API</b> (see docs/api-contracts.md): methods marked "Contract" are used by other modules
 * and must not change without their agreement. The owner may ADD new methods freely.
 * <p>
 * Owner: Md. Raiyan Takrim. Planned use cases (TODO):
 * <ul>
 *   <li>Manage chart of accounts, journals and taxes (CRUD)</li>
 *   <li>Post journal entries automatically from invoices and payments (Invoicing calls postJournalEntry)</li>
 *   <li>Monitor KPI dashboard</li>
 *   <li>Generate profit &amp; loss and balance sheet statements (from posted journal entries)</li>
 *   <li>Close and lock accounting periods (then reject postings into closed periods)</li>
 *   <li>Export financial reports to PDF/Excel</li>
 * </ul>
 * Uses no other module: KPIs and statements are built from Accounting's own journal entries.
 */
public interface AccountingService {

    /** UC: list the chart of accounts, ordered by code (PLACEHOLDER - owner replaces). */
    List<Account> listAccounts();

    /**
     * Contract (Invoicing: when an invoice/bill is validated or a payment is registered).
     * Posts a balanced journal entry. Use the codes in {@link StandardAccounts}. Example for a customer
     * invoice of RM 100: {@code JournalLine.debit(ACCOUNTS_RECEIVABLE, RM 100)} and
     * {@code JournalLine.credit(SALES_REVENUE, RM 100)}.
     *
     * @param sourceDocumentId the invoice, bill or payment that caused it, e.g. "INV-001"
     * @return the posted entry with its new id, e.g. "JE-001"
     * @throws IllegalArgumentException if there are fewer than 2 lines, a line does not have exactly one
     *         positive side (debit or credit), total debits != total credits, or an account code is unknown
     */
    JournalEntry postJournalEntry(String sourceDocumentId, LocalDate date, String description,
                                  List<JournalLine> lines);
}
