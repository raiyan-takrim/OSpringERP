# Test cases

One table per module. Every use case needs at least one positive and one negative case.
Run each case in **both** runtimes and record both results. Test-case IDs match the JUnit
`@DisplayName` where a unit test exists (e.g. `TC-ACC-03`).

## Module: Accounting & Financial Reporting (owner: Md. Raiyan Takrim)

Seed data: 9 accounts (1000-6000), journal entries JE-001..JE-006 (opening capital + November activity),
5 SST tax codes, no closed periods. Seeded balances: Cash RM 82,520.00, Receivables RM 5,840.00,
Payables RM 4,800.00, Capital RM 80,000.00, Sales RM 12,210.00, Purchases RM 6,150.00, Rent RM 2,500.00.
"Today" in the recorded runs: 2026-12-16. Spring steps start from the main menu with `5` (Accounting).

Unit tests: `module-accounting/accounting-core/src/test/java` (`.\mvnw.cmd -pl module-accounting/accounting-core -am test`).
"Pass" in the Spring / OSGi columns = run by hand with the same input in both runtimes and identical output.
Screenshots are in [`docs/report/screenshots/`](../report/screenshots/) (`acc-<nn>-spring.png` / `acc-<nn>-osgi.png`).

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-ACC-01 | UC-ACC-01 List accounts | Seed data | Spring: 1 / OSGi: `accounting:list` | 9 accounts 1000..6000 with type, normal side (Dr/Cr), balance, status | Pass | Pass | `AccountingServiceImplTest.listReturnsSeedData` | acc-01-spring.png, acc-01-osgi.png |
| TC-ACC-02 | UC-ACC-02 Contract: standard accounts exist | Seed data | (unit test) | 1000, 1100, 2000, 4000, 5000 present | | | `standardAccountsExist` | |
| TC-ACC-03 | UC-ACC-02 Post balanced entry | TC-ACC-07 done (account 6100 exists) | Spring: 12, `2026-12-10`, "Electricity, December", `6100:D:120`, `1000:C:120`, blank / OSGi: `accounting:post 2026-12-10 "Electricity, December" 6100:D:120 1000:C:120` | "Posted." entry JE-007, totals RM 120.00 / RM 120.00 | Pass | Pass | `postBalancedEntry` | acc-03-spring.png, acc-03-osgi.png |
| TC-ACC-04 | UC-ACC-02 Reject invalid entry | TC-ACC-07 done (account 6100 exists) | Spring: 12, `2026-12-10`, "Bad entry", `6100:D:120`, `1000:C:100`, blank / OSGi: `accounting:post 2026-12-10 "Bad entry" 6100:D:120 1000:C:100` | "ERROR: Entry is not balanced: debits RM 120.00, credits RM 100.00"; nothing posted. One-line, two-sided, unknown-account and no-date entries also rejected (unit test) | Pass | Pass | `rejectsInvalidEntries` | acc-04-spring.png, acc-04-osgi.png |
| TC-ACC-05 | UC-ACC-02 Balances come from the journal | Seed data | (unit test) | Cash RM 82,520.00 etc.; debit-side total = credit-side total | | | `seededBalancesAreBalanced` | |
| TC-ACC-06 | UC-ACC-02 Posting updates balances | Seed data | Post Dr 1100 / Cr 4000 RM 100, then list accounts | 1100 = RM 5,940.00, 4000 = RM 12,310.00 | | | `postingUpdatesBalances` | |
| TC-ACC-07 | UC-ACC-01 Add account | Seed data | Spring: 2, `6100`, `expense`, "Utilities Expense" / OSGi: `accounting:addaccount 6100 expense "Utilities Expense"` | "Account added: 6100 Utilities Expense (Expense, Active), balance RM 0.00" | Pass | Pass | `ChartOfAccountsTest.addAccount` | acc-07-spring.png, acc-07-osgi.png |
| TC-ACC-08 | UC-ACC-01 Add account (invalid) | Seed data | Code `61`, `61A0`, `0100`, duplicate `1000`, `6100` as ASSET, blank name | ERROR for each; chart unchanged | | | `addAccountRejectsInvalidInput` | |
| TC-ACC-09 | UC-ACC-01 Rename account | Seed data | Spring: 3, `1000`, "Maybank Current Account" / OSGi: `accounting:rename 1000 "Maybank Current Account"`; then unknown code `9999` | Renamed, balance unchanged RM 82,520.00; `9999` gives "ERROR: Unknown account code: 9999" | | | `renameAccount` | |
| TC-ACC-10 | UC-ACC-01 Deactivate / reactivate | TC-ACC-07 done | Deactivate 6100, post to 6100, reactivate 6100, post again | Posting to inactive account: "ERROR: Account 6100 is inactive"; after reactivation it is accepted | | | `deactivateAndReactivate` | |
| TC-ACC-11 | UC-ACC-01 Deactivate (not allowed) | Seed data | Spring: 4, `2000` / OSGi: `accounting:deactivate 2000` (unit test also: `6000` with a balance, deactivating twice) | "ERROR: Account 2000 is a standard account used by Invoicing and cannot be deactivated" | Pass | Pass | `deactivateRules` | acc-11-spring.png, acc-11-osgi.png |
| TC-ACC-12 | UC-ACC-01 List / add tax codes | Seed data | Spring: 6, then 7 `ST-10`, `10`, "Service tax 10%" / OSGi: `accounting:taxes`, `accounting:addtax ST-10 10 "Service tax 10%"` | 5 SST codes; then "Tax code added: ST-10 Service tax 10% (10.00%)" | | Pass (list) | `TaxCodeTest.listAndAddTaxCodes` | |
| TC-ACC-13 | UC-ACC-01 Add tax code (invalid) | Seed data | Code `sst-6`, `X`, duplicate `SST-10`; rate -1, 100.01, 6.125 | ERROR for each | | | `addTaxCodeRejectsInvalidInput` | |
| TC-ACC-14 | UC-ACC-01 Calculate tax | Seed data | Spring: 8, `SST-10`, `1250` / OSGi: `accounting:tax SST-10 1250` | Net RM 1,250.00, Tax RM 125.00, Gross RM 1,375.00 (unknown code / negative amount: ERROR) | Pass | Pass | `calculateTax` | acc-14-spring.png, acc-14-osgi.png |
| TC-ACC-15 | Input parsing (both runtimes) | - | `RM 1,250.50`, `6.5%`, ` expense `, `today`, `2026-11`, `6000:D:150`; bad `30/11/2026` | Parsed alike in both runtimes; bad input gives an ERROR line | | | `AccountingInputTest.parsesConsoleInput` | |
| TC-ACC-16 | UC-ACC-02 List / show journal entries | Seed data | Spring: 9, then 10 `JE-002` / OSGi: `accounting:journal`, `accounting:entry JE-002` | 6 entries JE-001..JE-006; JE-002 Dr 1100 / Cr 4000 RM 12,210.00 | Pass | Pass | `JournalAndLedgerTest.journalListsPostedEntries` | acc-16-spring.png, acc-16-osgi.png |
| TC-ACC-17 | UC-ACC-02 Account ledger | Seed data | Spring: 11, `1000` / OSGi: `accounting:ledger 1000` | 4 postings in date order, running balance RM 80,000.00 .. RM 82,520.00 | Pass | Pass | `ledgerRunningBalance` | acc-17-spring.png, acc-17-osgi.png |
| TC-ACC-18 | UC-ACC-02 Ledger (invalid) | Seed data | Ledger `9999` | "ERROR: Unknown account code: 9999" | | | `ledgerRejectsUnknownAccount` | |
| TC-ACC-19 | UC-ACC-03 Trial balance | Seed data | Spring: 13, blank / OSGi: `accounting:trialbalance` | 7 lines, TOTAL RM 97,010.00 / RM 97,010.00, "Debits equal credits." | Pass | Pass | `FinancialStatementsTest.trialBalanceBalances` | acc-19-spring.png, acc-19-osgi.png |
| TC-ACC-20 | UC-ACC-03 Profit & loss | Seed data | Spring: 14, `2026-11-01`, `2026-11-30` / OSGi: `accounting:pl 2026-11-01 2026-11-30` | Income RM 12,210.00, expenses RM 8,650.00, NET PROFIT RM 3,560.00 | Pass | Pass | `profitAndLossForNovember` | acc-20-spring.png, acc-20-osgi.png |
| TC-ACC-21 | UC-ACC-03 Profit & loss (invalid range) | Seed data | Spring: 14, `2026-12-01`, `2026-11-01` / OSGi: `accounting:pl 2026-12-01 2026-11-01` | "ERROR: From date 2026-12-01 is after to date 2026-11-01" | Pass | Pass | `profitAndLossRangeAndLoss` | acc-21-spring.png, acc-21-osgi.png |
| TC-ACC-22 | UC-ACC-03 Balance sheet | Seed data | Spring: 15, blank / OSGi: `accounting:bs` | Assets RM 88,360.00 = liabilities RM 4,800.00 + equity RM 83,560.00 (incl. net profit to date RM 3,560.00) | Pass | Pass | `balanceSheetBalances` | acc-22-spring.png, acc-22-osgi.png |
| TC-ACC-23 | UC-ACC-04 KPI dashboard | Seed data | Spring: 16, blank, blank / OSGi: `accounting:kpi` | Revenue RM 12,210.00, net margin 29.16 %, current ratio 18.41, "Alerts: none" | Pass | Pass | `KpiDashboardTest.yearToDateKpis` | acc-23-spring.png, acc-23-osgi.png |
| TC-ACC-24 | UC-ACC-04 KPI alerts | Seed data | Post `5000:D:100000` `2000:C:100000` dated 2026-12-01, then KPI dashboard | Net loss RM -96,440.00, current ratio 0.84, 3 alerts (net loss, ratio < 1, cash below payables) | Pass | Pass | `alertsFire` | acc-24-spring.png, acc-24-osgi.png |
| TC-ACC-25 | UC-ACC-04 KPI (no revenue / invalid period) | Seed data | KPI from 2026-12-01 to today; then from > to | Net margin "n/a (no revenue)"; invalid period: ERROR | | | `noRevenueAndInvalidPeriod` | |
| TC-ACC-26 | UC-ACC-05 Close period | Seed data | Spring: 18 `2026-11`, 17, then 12 dated `2026-11-28` / OSGi: `accounting:close 2026-11`, `accounting:periods`, `accounting:post 2026-11-28 "Late rent" 6000:D:50 1000:C:50` | "Period 2026-11 closed on 2026-12-16"; posting: "ERROR: Accounting period 2026-11 is closed: no postings allowed on 2026-11-28" | Pass | Pass | `PeriodClosingTest.closedPeriodRejectsPostings` | acc-26a-spring.png, acc-26b-spring.png, acc-26a-osgi.png, acc-26b-osgi.png |
| TC-ACC-27 | UC-ACC-05 Close period (not allowed) | Seed data | Spring: 18 `2026-12` / OSGi: `accounting:close 2026-12` | "ERROR: Period 2026-12 has not ended yet: only past months can be closed" | Pass | Pass | `closeRules` | acc-27-spring.png, acc-27-osgi.png |
| TC-ACC-28 | UC-ACC-05 Reopen period | TC-ACC-26 done | Spring: 19 `2026-11`, 17 / OSGi: `accounting:reopen 2026-11`, `accounting:periods` | "Period 2026-11 reopened"; closed list empty; postings accepted again | Pass | Pass | `reopenRules` | acc-28-spring.png, acc-28-osgi.png |
| TC-ACC-29 | UC-ACC-06 Export P&L to CSV (Excel) | Seed data | Spring: 20, `pl`, `csv`, `2026-11-01`, `2026-11-30` / OSGi: `accounting:export pl csv 2026-11-01 2026-11-30` | `exports/profit-and-loss_2026-11-01_2026-11-30.csv`; opens in Excel; both runtimes write identical files | Pass | Pass | `ReportExporterTest.exportsCsv` | acc-29-spring.png, acc-29-osgi.png, acc-29-excel.png |
| TC-ACC-30 | UC-ACC-06 Export balance sheet to PDF | Seed data | Spring: 20, `bs`, `pdf`, blank, blank / OSGi: `accounting:export bs pdf` | `exports/balance-sheet_2026-12-16.pdf`, A4, balanced totals | Pass | Pass | `exportsPdf` | acc-30-spring.png, acc-30-osgi.png, acc-30-pdf.png |
| TC-ACC-31 | UC-ACC-06 Export (invalid) | Seed data | Spring: 20, `cashflow`, `pdf` / OSGi: `accounting:export cashflow pdf` | "ERROR: Unknown report: cashflow (use tb, pl or bs)"; no file written | Pass | Pass | `rejectsInvalidExports` | acc-31-spring.png, acc-31-osgi.png |
| TC-ACC-32 | UC-ACC-06 Export default dates | Seed data | `accounting:export pl excel` | `profit-and-loss_<1 Jan>_<today>.csv` | | | `exportsFromTypedInput` | |

Cross-module: `CrossModuleContractTest` (technical lead) posts an Invoicing journal entry through the frozen
`postJournalEntry` contract and stays green.

---

# User acceptance testing (UAT)

Performed by a team member who is **not** the module owner, acting as the end user (the company accountant).

| UAT ID | Scenario (business language) | Tester | Runtime | Steps | Expected | Actual | Pass/Fail | Date | Comments |
|---|---|---|---|---|---|---|---|---|---|
| UAT-ACC-01 | The accountant opens an expense account for electricity | | Spring | Accounting > 2, `6100`, `expense`, "Utilities Expense"; then 1 | 6100 listed, Active, RM 0.00 | | | | |
| UAT-ACC-02 | The accountant records December's electricity bill by hand | | OSGi | `accounting:post today "Electricity" 6100:D:120 1000:C:120`, then `accounting:ledger 1000` | Entry posted; cash ledger ends RM 82,400.00 | | | | |
| UAT-ACC-03 | The owner reads November's profit | | Spring | Accounting > 14, `2026-11-01`, `2026-11-30` | NET PROFIT RM 3,560.00 | | | | |
| UAT-ACC-04 | The owner checks the business's health | | OSGi | `accounting:kpi` | KPI table, "Alerts: none" | | | | |
| UAT-ACC-05 | The accountant locks November, then a late November bill cannot be posted | | Spring | 18 `2026-11`; 12 dated `2026-11-28` | Posting refused with "period 2026-11 is closed" | | | | |
| UAT-ACC-06 | The accountant sends the balance sheet to the bank as PDF and the P&L to Excel | | OSGi | `accounting:export bs pdf`, `accounting:export pl csv` | Two files in `exports/` that open in a PDF reader and in Excel | | | | |
| UAT-ACC-07 | Invoicing keeps working when Accounting is stopped and restarted | | OSGi | `lb`, `stop <accounting id>`, `invoicing:list`, `start <accounting id>`, `invoicing:list` | Invoicing unavailable while Accounting is stopped; back after restart | | | | See acc-osgi-dynamic.png (owner's rehearsal) |
