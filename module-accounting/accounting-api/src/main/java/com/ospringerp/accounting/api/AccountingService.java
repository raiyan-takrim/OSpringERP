package com.ospringerp.accounting.api;

import com.ospringerp.common.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

/**
 * Accounting &amp; Financial Reporting - public service contract.
 * <p>
 * <b>FROZEN API</b> (see docs/api-contracts.md): methods marked "Contract" are used by other modules
 * and must not change without their agreement. All other methods are used only by Accounting itself.
 * <p>
 * Owner: Md. Raiyan Takrim. Use cases:
 * <ul>
 *   <li>UC-ACC-01 Manage chart of accounts, journals and taxes</li>
 *   <li>UC-ACC-02 Post journal entries automatically from invoices and payments (Invoicing calls postJournalEntry)</li>
 *   <li>UC-ACC-03 Generate profit &amp; loss and balance sheet statements</li>
 *   <li>UC-ACC-04 Monitor KPI dashboard</li>
 *   <li>UC-ACC-05 Close and lock accounting periods</li>
 *   <li>UC-ACC-06 Export financial reports to PDF/Excel</li>
 * </ul>
 * Uses no other module: balances, KPIs and statements are built from Accounting's own journal entries.
 */
public interface AccountingService {

    // ------------------------------------------------------------------ UC-ACC-01 chart of accounts

    /** UC-ACC-01: the chart of accounts ordered by code, each with its current balance. */
    List<Account> listAccounts();

    /** UC-ACC-01: one account with its current balance; empty if the code is unknown. */
    Optional<Account> findAccount(String code);

    /**
     * UC-ACC-01: adds an active account with a zero balance.
     *
     * @param code 4 digits; the first digit must match the type (1 asset, 2 liability, 3 equity,
     *             4 income, 5-9 expense)
     * @throws IllegalArgumentException if the code is malformed or already used, the code does not match the
     *         type, or the name is blank
     */
    Account addAccount(String code, String name, AccountType type);

    /**
     * UC-ACC-01: renames an account. Posted entries keep pointing to the same code.
     *
     * @throws AccountNotFoundException if the code is unknown
     * @throws IllegalArgumentException if the new name is blank
     */
    Account renameAccount(String code, String newName);

    /**
     * UC-ACC-01: deactivates an account so it accepts no new postings. Its history is kept.
     *
     * @throws AccountNotFoundException if the code is unknown
     * @throws IllegalStateException if it is a {@link StandardAccounts} code, already inactive, or its balance
     *         is not zero
     */
    Account deactivateAccount(String code);

    /**
     * UC-ACC-01: makes an inactive account accept postings again.
     *
     * @throws AccountNotFoundException if the code is unknown
     * @throws IllegalStateException if it is already active
     */
    Account reactivateAccount(String code);

    /** UC-ACC-01: all tax codes, ordered by code. */
    List<TaxCode> listTaxCodes();

    /**
     * UC-ACC-01: adds a tax code.
     *
     * @param code        2-12 characters: capital letters, digits and '-', e.g. "SST-10"
     * @param ratePercent 0 to 100, at most 2 decimals
     * @throws IllegalArgumentException if the code is malformed or already used, the description is blank,
     *         or the rate is out of range
     */
    TaxCode addTaxCode(String code, String description, BigDecimal ratePercent);

    /**
     * UC-ACC-01: applies a tax code to a net amount (tax rounded half-up to the sen).
     *
     * @throws IllegalArgumentException if the tax code is unknown or the amount is negative
     */
    TaxCalculation calculateTax(String taxCode, Money netAmount);

    // ------------------------------------------------------------------ UC-ACC-02 journal entries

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
     *         or inactive; {@link PeriodClosedException} (a subtype) if the date is in a closed period
     */
    JournalEntry postJournalEntry(String sourceDocumentId, LocalDate date, String description,
                                  List<JournalLine> lines);

    /** UC-ACC-02: all posted journal entries, ordered by id (= posting order). */
    List<JournalEntry> listJournalEntries();

    /** UC-ACC-02: one journal entry; empty if the id is unknown. */
    Optional<JournalEntry> findJournalEntry(String entryId);

    /**
     * UC-ACC-02: the general ledger of one account: every posting to it in date order, with a running balance.
     *
     * @throws AccountNotFoundException if the code is unknown
     */
    List<LedgerLine> ledger(String accountCode);

    // ------------------------------------------------------------------ UC-ACC-03 financial statements

    /**
     * UC-ACC-03: trial balance of all entries dated on or before {@code asOf}.
     *
     * @throws IllegalArgumentException if {@code asOf} is null
     */
    TrialBalance trialBalance(LocalDate asOf);

    /**
     * UC-ACC-03: profit &amp; loss of the entries dated {@code from} to {@code to}, both included.
     *
     * @throws IllegalArgumentException if a date is null or {@code from} is after {@code to}
     */
    ProfitAndLoss profitAndLoss(LocalDate from, LocalDate to);

    /**
     * UC-ACC-03: balance sheet of all entries dated on or before {@code asOf}.
     *
     * @throws IllegalArgumentException if {@code asOf} is null
     */
    BalanceSheet balanceSheet(LocalDate asOf);

    // ------------------------------------------------------------------ UC-ACC-04 KPI dashboard

    /**
     * UC-ACC-04: key performance indicators and alerts for the period {@code from}..{@code to}.
     *
     * @throws IllegalArgumentException if a date is null or {@code from} is after {@code to}
     */
    KpiDashboard kpiDashboard(LocalDate from, LocalDate to);

    // ------------------------------------------------------------------ UC-ACC-05 period closing

    /** UC-ACC-05: closed periods, oldest first. */
    List<ClosedPeriod> listClosedPeriods();

    /**
     * UC-ACC-05: closes (locks) a month. From then on {@link #postJournalEntry} rejects entries dated in it.
     *
     * @throws IllegalArgumentException if {@code period} is null
     * @throws IllegalStateException if the month has not ended yet or is already closed
     */
    ClosedPeriod closePeriod(YearMonth period);

    /**
     * UC-ACC-05: reopens a closed month, e.g. to post a correction.
     *
     * @throws IllegalArgumentException if {@code period} is null
     * @throws IllegalStateException if the month is not closed, or a later month is still closed
     *         (reopen the latest one first)
     */
    void reopenPeriod(YearMonth period);
}
