# Use case descriptions: Accounting & Financial Reporting

Module owner: Md. Raiyan Takrim. Module: `module-accounting`. Test cases: [accounting-test-cases.md](../testing/accounting-test-cases.md).

Actors: **Accountant** (maintains the books), **Business Owner** (reads reports), **Invoicing module**
(posts entries through `AccountingService.postJournalEntry`). Accounting uses no other module.

Design notes that apply to every use case:

- The journal is the single source of truth. Account balances, statements and KPIs are always computed
  from posted journal entries, so the books cannot drift out of balance.
- Balances are shown on each account's normal side: assets and expenses are debit-normal; liabilities,
  equity and income are credit-normal.
- All output comes from `AccountingView`, and all typed input is parsed by `AccountingInput`. The Spring
  menu and the Gogo commands therefore behave identically.

---

## UC-ACC-01 Manage chart of accounts, journals and taxes

| Field | Description |
|---|---|
| **Use case ID** | UC-ACC-01 |
| **Use case name** | Manage chart of accounts, journals and taxes |
| **Module / Owner** | Accounting & Financial Reporting / Md. Raiyan Takrim |
| **Primary actor** | Accountant |
| **Secondary actors** | - |
| **Description** | Lists, adds, renames, deactivates and reactivates accounts; lists and adds tax codes; calculates tax on an amount. |
| **Pre-conditions** | Seed chart of accounts and SST codes loaded; user is in the Accounting menu / Gogo shell. |
| **Post-conditions (success)** | Chart of accounts / tax codes changed and shown. |
| **Post-conditions (failure)** | Nothing changed; error message shown. |
| **Trigger** | Menu options 1-8 (Spring) or `accounting:list`, `addaccount`, `rename`, `deactivate`, `reactivate`, `taxes`, `addtax`, `tax` (OSGi). |

**Main flow (add account)**

1. Accountant enters code, type and name.
2. System checks the code is 4 digits and its first digit matches the type.
3. System checks the code is not used yet and the name is not blank.
4. System saves the account as Active with a zero balance and shows it.

**Alternative / exception flows**

- 2a. Malformed code or wrong range: "Account code must be 4 digits" / "Account code 6100 is in the Expense range, not Asset".
- 3a. Duplicate code: "Account code already exists: 1000".
- Deactivate: rejected for a standard account (Invoicing posts to it), an account with a non-zero balance, or one already inactive.
- Inactive accounts reject new postings ("Account 6100 is inactive") until they are reactivated.
- Add tax code: the code must be 2-12 of A-Z, 0-9 and '-' and must be unique; the rate must be 0-100 with at most 2 decimals.
- Calculate tax: unknown code or negative amount gives an error.

**Business rules:** code ranges 1xxx asset, 2xxx liability, 3xxx equity, 4xxx income, 5xxx-9xxx expense.
Standard accounts 1000/1100/2000/4000/5000 always exist and stay active. Tax = net x rate / 100, rounded half-up to the sen.
**Includes / extends:** -
**Spring entry point:** `AccountingMenu` options 1-8 &nbsp;|&nbsp; **OSGi entry point:** `accounting:list` ... `accounting:tax`

---

## UC-ACC-02 Post journal entries automatically from invoices and payments

| Field | Description |
|---|---|
| **Use case ID** | UC-ACC-02 |
| **Use case name** | Post journal entries (automatically from invoices and payments, or manually) |
| **Module / Owner** | Accounting & Financial Reporting / Md. Raiyan Takrim |
| **Primary actor** | Invoicing module (automatic); Accountant (manual entries) |
| **Secondary actors** | - |
| **Description** | Validates and posts a balanced double-entry journal entry, and lets the accountant review the journal and each account's ledger. |
| **Pre-conditions** | Accounts used by the entry exist and are active; the entry date is in an open period. |
| **Post-conditions (success)** | Entry `JE-nnn` stored; balances, ledgers and reports include it. |
| **Post-conditions (failure)** | Nothing posted; `IllegalArgumentException` (Invoicing) / error message (console). |
| **Trigger** | Invoicing validates an invoice/bill or registers a payment (`postJournalEntry` contract); or menu 12 / `accounting:post`. Review: menu 9-11 / `accounting:journal`, `entry`, `ledger`. |

**Main flow**

1. Caller supplies source document, date, description and at least 2 lines (`code:D|C:amount` in the console).
2. System checks the date is present and its month is not closed.
3. System checks each line has exactly one positive side and an existing, active account.
4. System checks total debits = total credits.
5. System stores the entry with the next id and shows it.

**Alternative / exception flows**

- 1a. Fewer than 2 lines: "A journal entry needs at least 2 lines".
- 2a. Closed month: `PeriodClosedException` (a subtype of `IllegalArgumentException`, so the frozen contract still holds).
- 3a. Unknown account: `AccountNotFoundException` "Unknown account code: 9999"; inactive account: "Account 6100 is inactive".
- 4a. Not balanced: "Entry is not balanced: debits RM 120.00, credits RM 100.00".

**Business rules:** Invoicing posts Dr 1100 / Cr 4000 (invoice), Dr 1000 / Cr 1100 (payment), Dr 5000 / Cr 2000 (bill),
Dr 2000 / Cr 1000 (bill paid). Manual entries get source `MANUAL`. The ledger is sorted by date with a running balance.
**Includes / extends:** <<include>> Check period is open (UC-ACC-05)
**Spring entry point:** `AccountingMenu` options 9-12 &nbsp;|&nbsp; **OSGi entry point:** `accounting:journal`, `entry`, `ledger`, `post`

---

## UC-ACC-03 Generate profit & loss and balance sheet statements

| Field | Description |
|---|---|
| **Use case ID** | UC-ACC-03 |
| **Use case name** | Generate profit & loss and balance sheet statements |
| **Module / Owner** | Accounting & Financial Reporting / Md. Raiyan Takrim |
| **Primary actor** | Business Owner / Accountant |
| **Secondary actors** | - |
| **Description** | Builds the trial balance, the profit & loss statement for a date range, and the balance sheet as of a date. |
| **Pre-conditions** | Journal entries posted. |
| **Post-conditions (success)** | Statement shown with totals and a balance check. |
| **Post-conditions (failure)** | Error message shown. |
| **Trigger** | Menu 13-15 or `accounting:trialbalance [asOf]`, `accounting:pl [from to]`, `accounting:bs [asOf]`. |

**Main flow (profit & loss)**

1. Actor enters from and to dates (blank = 1 January this year .. today).
2. System checks from <= to.
3. System sums each income and expense account over the entries dated in the range.
4. System shows income, expenses, their totals and the net profit (or net loss).

**Alternative / exception flows**

- 1a. Unparseable date: "Not a date: 30/11/2026 (use yyyy-mm-dd ...)".
- 2a. From after to: "From date 2026-12-01 is after to date 2026-11-01".

**Business rules:** trial balance debits = credits. Balance sheet: assets = liabilities + equity, where equity includes
"Net profit to date (not yet closed)" because profit is not transferred to Retained Earnings automatically.
Zero-balance accounts are omitted.
**Includes / extends:** <<extend>> Export financial reports (UC-ACC-06)
**Spring entry point:** `AccountingMenu` options 13-15 &nbsp;|&nbsp; **OSGi entry point:** `accounting:trialbalance`, `pl`, `bs`

---

## UC-ACC-04 Monitor KPI dashboard

| Field | Description |
|---|---|
| **Use case ID** | UC-ACC-04 |
| **Use case name** | Monitor KPI dashboard |
| **Module / Owner** | Accounting & Financial Reporting / Md. Raiyan Takrim |
| **Primary actor** | Business Owner |
| **Secondary actors** | - |
| **Description** | Shows key indicators for a period and warns about unhealthy figures. |
| **Pre-conditions** | Journal entries posted. |
| **Post-conditions (success)** | KPI table and alerts shown. |
| **Post-conditions (failure)** | Error message shown. |
| **Trigger** | Menu 16 or `accounting:kpi [from to]`. |

**Main flow**

1. Owner enters the period (blank = year to date).
2. System computes revenue, expenses, net profit and net margin for the period.
3. System computes cash, receivables, payables, current assets/liabilities, current ratio and working capital at the period end.
4. System evaluates the alert rules and shows the table plus alerts (or "Alerts: none").

**Alternative / exception flows**

- 1a. Invalid period: same errors as UC-ACC-03.
- 2a. No revenue: net margin shown as "n/a (no revenue)". 3a. No liabilities: current ratio "n/a".

**Business rules (alerts):** net loss; current ratio below 1.00; cash below accounts payable; receivables above 50% of
the period's revenue. All asset/liability accounts count as current (no long-term accounts in the chart).
**Includes / extends:** <<include>> Generate profit & loss (UC-ACC-03)
**Spring entry point:** `AccountingMenu` option 16 &nbsp;|&nbsp; **OSGi entry point:** `accounting:kpi`

---

## UC-ACC-05 Close and lock accounting periods

| Field | Description |
|---|---|
| **Use case ID** | UC-ACC-05 |
| **Use case name** | Close and lock accounting periods |
| **Module / Owner** | Accounting & Financial Reporting / Md. Raiyan Takrim |
| **Primary actor** | Accountant |
| **Secondary actors** | Invoicing module (its postings into a closed month are refused) |
| **Description** | Locks a finished month so its figures can no longer change; reopens it for corrections. |
| **Pre-conditions** | The month has ended. |
| **Post-conditions (success)** | Month listed as closed; postings dated in it are rejected. |
| **Post-conditions (failure)** | Nothing changed; error message shown. |
| **Trigger** | Menu 17-19 or `accounting:periods`, `accounting:close yyyy-mm`, `accounting:reopen yyyy-mm`. |

**Main flow (close)**

1. Accountant enters the month (yyyy-mm).
2. System checks the month is before the current month and not already closed.
3. System records the month as closed today and confirms.

**Alternative / exception flows**

- 2a. Current or future month: "Period 2026-12 has not ended yet: only past months can be closed".
- 2b. Already closed: "Period 2026-11 is already closed".
- Reopen: the month must be closed and no later month may be closed ("reopen it first").

**Business rules:** closing does not change balances; reports over closed months still work.
**Includes / extends:** <<extend>> Post journal entries (UC-ACC-02): the period check
**Spring entry point:** `AccountingMenu` options 17-19 &nbsp;|&nbsp; **OSGi entry point:** `accounting:periods`, `close`, `reopen`

---

## UC-ACC-06 Export financial reports to PDF/Excel

| Field | Description |
|---|---|
| **Use case ID** | UC-ACC-06 |
| **Use case name** | Export financial reports to PDF/Excel |
| **Module / Owner** | Accounting & Financial Reporting / Md. Raiyan Takrim |
| **Primary actor** | Accountant / Business Owner |
| **Secondary actors** | - |
| **Description** | Writes the trial balance, profit & loss or balance sheet to a CSV file (opens in Excel) or an A4 PDF. |
| **Pre-conditions** | The export folder is writable (`exports/` by default, property `accounting.export-dir`). |
| **Post-conditions (success)** | File written, e.g. `exports/profit-and-loss_2026-01-01_2026-12-16.pdf`; its path is shown. |
| **Post-conditions (failure)** | No file written; error message shown. |
| **Trigger** | Menu 20 or `accounting:export <tb\|pl\|bs> <csv\|pdf> [asOf \| from to]`. |

**Main flow**

1. Actor chooses the report (tb, pl, bs), the format (csv, pdf) and the dates.
2. System builds the statement (UC-ACC-03).
3. System renders it: CSV (UTF-8 with BOM, plain amounts) or PDF (OpenPDF, header row, right-aligned amounts).
4. System writes the file (replacing one with the same name) and shows the full path.

**Alternative / exception flows**

- 1a. Unknown report or format: "Unknown report: cashflow (use tb, pl or bs)" / "Unknown format: docx (use csv or pdf)".
- 2a. Invalid dates: as UC-ACC-03.
- 4a. Folder not writable: "Could not write ...".

**Business rules:** file name = report + dates + extension. OSGi: OpenPDF is embedded privately in the accounting bundle.
**Includes / extends:** <<include>> Generate statements (UC-ACC-03)
**Spring entry point:** `AccountingMenu` option 20 &nbsp;|&nbsp; **OSGi entry point:** `accounting:export`
