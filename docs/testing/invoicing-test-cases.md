# Test cases: Invoicing & Payments

Owner: Kristern Lim Yu Xi. Copied from `test-case-template.md`.

- **Spring result:** "Pass" means the JUnit test passed (`.\mvnw.cmd clean install`, 2026-12-16). The main flows and
  errors were also run through the Spring menu, with scripted input.
- **OSGi result:** all six use cases were run with Gogo commands on 2026-12-27, and the output matched the Spring menu.
  "n/a" = only testable in a unit test.
- **Screenshots:** in `docs/report/screenshots/`. Spring: two sessions on 2026-12-16. OSGi: four sessions on 2026-12-28.
  Invoice and journal ids can differ from the steps below. "n/a" = only testable in a unit test.
- **Spring menu path:** main menu `4` (Invoicing & Payments), then the option number shown in Steps.
- **Seed data:** INV-001 (OPEN), INV-002 (PAID by PAY-001), BILL-001 (OPEN).
- **Unit tests:** `InvoicingServiceImplTest`, with Accounting mocked; "today" = 2026-12-14.

Run the unit tests only:

```powershell
.\mvnw.cmd -pl module-invoicing/invoicing-core -am test
```

## Module: Invoicing & Payments

### UC-IVC-01 Manage customer invoices and vendor bills

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-IVC-01 | List all | Seed data loaded | Option 1 | BILL-001, INV-001, INV-002 | Pass | Pass (`invoicing:list`) | `listReturnsSeedData` | ivc-01-spring.png, ivc-01-osgi.png |
| TC-IVC-02 | Create customer invoice | SO-002 not invoiced | Option 5: SO-002, C-002, Syarikat Pejabat Moden, 2520.00 | "Created INV-003 (DRAFT)", due today + 30 | Pass | Pass (`invoicing:newinvoice`) | `createCustomerInvoice` | ivc-02-spring.png, ivc-02-osgi.png |
| TC-IVC-03 | Create vendor bill | PO-002 not billed | Option 6: PO-002, V-002, Besi Kuat Hardware, 1350 | "Created BILL-002 (DRAFT)" | Pass | Pass (`invoicing:newbill`) | `createVendorBill` | ivc-03-spring.png, ivc-03-osgi.png |
| TC-IVC-04 | Create (invalid) | - | Amount 0; SO-003 again | "Amount must be positive"; "SO-003 already has an invoice" | Pass | Pass (`invoicing:newinvoice`) | `rejectsInvalid` | ivc-04-spring(1).png, ivc-04-spring(2).png, ivc-04-osgi.png |
| TC-IVC-05 | Outstanding total per partner | - | (unit test only) | C-003 RM 5,840.00; C-001 RM 0.00 | Pass | n/a | `outstandingAmount` | n/a |
| TC-IVC-06 | List by type | Seed data loaded | Option 2; option 3 | INV-001 and INV-002; BILL-001 | Pass | Pass (`invoicing:invoices`, `invoicing:bills`) | `listByType` | ivc-06-spring.png, ivc-06-osgi.png |
| TC-IVC-07 | View | - | Option 4: INV-001; INV-999 | INV-001 details; "Unknown invoice: INV-999" | Pass | Pass (`invoicing:view`) | `findInvoice` | ivc-07-spring(1).png, ivc-07-spring(2).png, ivc-07-osgi.png |
| TC-IVC-08 | Edit draft | INV-003 DRAFT | Option 7: INV-003, new amount, earlier date | Amount and date updated; due date still 30 days later | Pass | Pass (`invoicing:edit`) | `updateDraft` | ivc-08-spring.png, ivc-08-osgi.png |
| TC-IVC-09 | Edit (invalid) | - | Option 7: INV-001 (OPEN); future date; amount 0 or negative; INV-999 | Error message; invoice unchanged | Pass | Pass (`invoicing:edit`) | `updateDraftInvalid` | ivc-09-spring(1).png, ivc-09-spring(2).png, ivc-09-osgi.png |
| TC-IVC-10 | Cancel draft | INV-003 DRAFT | Option 8: INV-003; then option 5 for SO-002 again | INV-003 CANCELLED, original amount kept, Due shows "-"; new invoice is INV-004 | Pass | Pass (`invoicing:cancel`, `invoicing:newinvoice`) | `cancelDraft`, `InvoicingViewTest` | ivc-10-spring.png, ivc-10-osgi.png |
| TC-IVC-11 | Cancel (invalid) | - | Option 8: INV-001 (OPEN), INV-002 (PAID), INV-003 twice, INV-999 | "only DRAFT invoices can be cancelled"; unknown invoice error | Pass | Pass (`invoicing:cancel`) | `cancelInvalid` | ivc-11-spring.png, ivc-11-osgi.png |
| TC-IVC-12 | Create with missing values | - | OSGi: "" as a value (the Spring menu asks again if blank) | Error; nothing saved | Pass | Pass (`invoicing:newinvoice`) | `createRequiresText` | ivc-12-osgi.png |

### UC-IVC-02 Validate invoice from draft to open

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-IVC-13 | Validate customer invoice | INV-003 DRAFT | Option 9: INV-003 | INV-003 OPEN; "Posted JE-007 to Accounting: debit 1100, credit 4000" (JE-001 in older screenshots, before Accounting had seed entries) | Pass | Pass (`invoicing:validate`) | `validateCustomerInvoice` | ivc-13-spring.png, ivc-13-osgi.png |
| TC-IVC-14 | Validate vendor bill | BILL-002 DRAFT | Option 9: BILL-002 | BILL-002 OPEN; debit 5000, credit 2000 | Pass | Pass (`invoicing:validate`) | `validateVendorBill` | ivc-14-spring.png, ivc-14-osgi.png |
| TC-IVC-15 | Validate (invalid) | - | Option 9: INV-001 (OPEN), INV-002 (PAID), a cancelled invoice, INV-999 | "only DRAFT invoices can be validated"; unknown invoice error; nothing posted | Pass | Pass (`invoicing:validate`) | `validateInvalid` | ivc-15-spring.png, ivc-15-osgi.png |
| TC-IVC-16 | Accounting refuses the entry | Month 2026-11 closed in Accounting (unit test: Accounting throws) | Validate a DRAFT dated 2026-11-20 | "Accounting period 2026-11 is closed"; invoice stays DRAFT and editable | Pass | Pass (`invoicing:validate`) | `accountingRefusesEntry` | ivc-16-osgi.png |
| TC-IVC-17 | Validated invoice is locked | INV-003 OPEN | Options 7, 8 and 9 on INV-003 | "only DRAFT invoices can be edited / cancelled / validated"; posted once | Pass | Pass (`invoicing:edit`, `invoicing:cancel`, `invoicing:validate`) | `validatedInvoiceIsLocked` | ivc-17-spring.png, ivc-17-osgi.png |

### UC-IVC-03 Register full or partial payments

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-IVC-18 | Pay in full | INV-001 OPEN | Option 10: INV-001, blank, blank | PAID, RM 0.00 due; debit 1000, credit 1100 | Pass | Pass (`invoicing:pay`) | `payInFull` | ivc-18-spring.png, ivc-18-osgi.png |
| TC-IVC-19 | Pay in parts | INV-001 OPEN | Option 10: INV-001, 2000; then 3840; then option 4: INV-001 | PARTIALLY_PAID, RM 3,840.00 due; then PAID; both payments listed | Pass | Pass (`invoicing:pay`, `invoicing:view`) | `payInParts` | ivc-19-spring(1).png, ivc-19-spring(2).png, ivc-19-osgi(1).png, ivc-19-osgi(2).png |
| TC-IVC-20 | Pay vendor bill | BILL-001 OPEN | Option 10: BILL-001, blank, blank | PAID; debit 2000, credit 1000 | Pass | Pass (`invoicing:pay`) | `payVendorBill` | ivc-20-spring.png, ivc-20-osgi.png |
| TC-IVC-21 | Payment (invalid values) | INV-001 OPEN | Option 10: more than due; 0; future date; date before the invoice | Error message; nothing posted | Pass | Pass (`invoicing:pay`) | `paymentInvalidValues` | ivc-21-spring.png, ivc-21-osgi.png |
| TC-IVC-22 | Payment (invalid status) | - | Option 10: a DRAFT, INV-002 (PAID), a cancelled invoice, INV-999 | "only OPEN or PARTIALLY_PAID invoices can be paid"; unknown invoice error | Pass | Pass (`invoicing:pay`) | `paymentInvalidStatus` | ivc-22-spring.png, ivc-22-osgi.png |
| TC-IVC-23 | Accounting refuses the entry | Month 2026-11 closed in Accounting (unit test: Accounting throws) | Pay INV-001, 100, dated 2026-11-25 | "Accounting period 2026-11 is closed"; no payment saved; invoice unchanged | Pass | Pass (`invoicing:pay`) | `accountingRefusesPayment` | ivc-23-osgi.png |

### UC-IVC-04 Calculate due dates from payment terms

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-IVC-24 | Set payment terms | INV-003 DRAFT | Option 12: INV-003, 2 (Net 7) | Due date = invoice date + 7 days; "Terms: Net 7" | Pass | Pass (`invoicing:terms`) | `setPaymentTerm`, `InvoicingViewTest.showsTerms` | ivc-24-spring.png, ivc-24-osgi.png |
| TC-IVC-25 | Terms kept when the date changes | INV-003 DRAFT, Net 7 | Option 7: INV-003, blank, earlier date | Due date still 7 days after the new invoice date | Pass | Pass (`invoicing:edit`) | `termsKeptWhenDateChanges` | ivc-25-spring.png, ivc-25-osgi.png |
| TC-IVC-26 | Set terms (invalid) | - | Option 12: INV-001 (OPEN); INV-999; choice 9 | Error message; due date unchanged | Pass | Pass (`invoicing:terms`) | `setPaymentTermInvalid` | ivc-26-spring.png, ivc-26-osgi.png |

### UC-IVC-05 Send overdue invoice reminders

To get an overdue invoice before 2026-12-19: create INV-003 (option 5), date it 2026-11-20 (option 7), set Net 7
(option 12) and validate it (option 9). INV-001 is overdue from 2026-12-19, so the OSGi run used it instead of INV-003.

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-IVC-27 | List overdue invoices | INV-003 overdue | Option 13 | INV-003 listed; BILL-001 (a vendor bill) not listed | Pass | Pass (`invoicing:overdue`) | `listOverdue` | ivc-28-spring(1).png, ivc-27-osgi.png |
| TC-IVC-28 | Send reminders | INV-003 overdue | Option 14; then option 15 | Message to the customer with days overdue and amount due; REM-001 in the history | Pass | Pass (`invoicing:remind`, `invoicing:reminders`) | `sendReminders` | ivc-28-spring(1).png, ivc-28-spring(2).png, ivc-28-spring(3).png, ivc-28-osgi.png |
| TC-IVC-29 | One reminder per day | After TC-IVC-28 | Option 14 again | "No reminders to send"; a new one is possible the next day (unit test) | Pass | Pass (`invoicing:remind`) | `oneReminderPerDay` | ivc-29-spring.png, ivc-29-osgi.png |
| TC-IVC-30 | Nothing owed | No overdue invoices | Options 13 and 14 | "No overdue customer invoices."; "No reminders to send" | Pass | Pass (`invoicing:overdue`, `invoicing:remind`) | `noReminderWhenNothingOwed` | ivc-30-spring.png, ivc-30-osgi.png |

### UC-IVC-06 Generate AR/AP aging report

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-IVC-31 | AR and AP report | Seed data loaded, before 2026-12-19 | Option 16 | AR: C-003 RM 5,840.00 not due; AP: V-001 RM 4,800.00 in 1-30 days. (Spring screenshot: INV-001 is already paid and INV-003 is overdue. OSGi screenshot: taken after 2026-12-19, so INV-001 is in 1-30 days) | Pass | Pass (`invoicing:aging`) | `agingSeparatesArAndAp` | ivc-31-spring.png, ivc-31-osgi.png |
| TC-IVC-32 | Group boundaries | - | (unit test only) | Changes group at 0/1, 30/31, 60/61 and 90/91 days | Pass | n/a | `agingBoundaries` | n/a |
| TC-IVC-33 | Totals per partner | Part payment and a second invoice | (unit test only) | Only the amount still due is added up | Pass | n/a | `agingAddsUpPerPartner` | n/a |
| TC-IVC-34 | Nothing owed | INV-001 and BILL-001 paid (option 10) | Option 16 | "Nothing outstanding." for AR and AP | Pass | Pass (`invoicing:aging`) | `agingLeavesOutNotOwed` | ivc-34-spring.png, ivc-34-osgi.png |

### OSGi only: dynamic services

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-IVC-35 | Accounting stopped and restarted | INV-001 part paid, one reminder sent | `lb` to find the Accounting bundle id; `stop <id>`; `invoicing:list`; `start <id>`; `invoicing:view INV-001`; `invoicing:reminders` | Invoicing goes offline ("Command not found"), then comes back with its invoices, payments and reminders kept. Accounting reloads its seed data, so its journal numbering starts again at JE-007 | n/a | Pass | n/a | ivc-35-osgi(1).png, ivc-35-osgi(2).png, ivc-35-osgi(3).png |

---

# User acceptance testing (UAT)

Performed by a team member who is **not** the module owner, acting as the end user. Restart the application
before each scenario so the seed data is fresh. Steps start in the Invoicing menu (main menu option 4):
`5: SO-002, C-002` means choose option 5, then type each value. "blank" = just press Enter.
For OSGi, type each command at the `g!` prompt; `stop 0` closes the program. In UAT-IVC-13, 2 is the id of
"Accounting :: OSGi bundle" in `lb`.

| UAT ID | Scenario (business language) | Tester | Runtime | Steps | Expected | Actual | Pass/Fail | Date | Comments |
|---|---|---|---|---|---|---|---|---|---|
| UAT-IVC-01 | A clerk invoices an order, corrects the amount, then cancels the invoice | Raiyan Takrim | Spring | 5: SO-002, C-002, Syarikat Pejabat Moden, 2520; 7: INV-003, 2400, blank; 8: INV-003; 1 | Draft created, updated to RM 2,400.00, then CANCELLED with "-" under Due | INV-003 created as DRAFT for RM 2,520.00, updated to RM 2,400.00 (due date unchanged, 2027-01-19), then "Cancelled INV-003."; option 1 lists it as CANCELLED with "-" under Due | Pass | 2026-12-20 | Draft correction and cancel work as a clerk expects; the cancelled invoice is kept in the list for the record. Screenshot: ivc-uat-01-spring.png |
| UAT-IVC-02 | An accounts officer approves an invoice, then tries to change it | Raiyan Takrim | Spring | 5: SO-001, C-001, Kedai Perabot Jaya, 1200; 9: INV-003; 7: INV-003, 1000, blank | OPEN and posted to Accounting (debit 1100, credit 4000); the change is refused | INV-003 OPEN; "Posted JE-001 to Accounting: debit 1100, credit 4000, RM 1,200.00"; the edit is refused: "INV-003 is OPEN: only DRAFT invoices can be edited" | Pass | 2026-12-20 | Approved invoices cannot be changed, and the error says why. Screenshot: ivc-uat-02-spring.png |
| UAT-IVC-03 | A customer pays part of an invoice, tries to pay too much, then pays the rest | Raiyan Takrim | Spring | 10: INV-001, 2000, blank; 10: INV-001, 5000, blank; 10: INV-001, blank, blank | PARTIALLY_PAID with RM 3,840.00 due; RM 5,000 refused; then PAID with RM 0.00 due | PAY-002 RM 2,000.00 → PARTIALLY_PAID, RM 3,840.00 due (JE-001 debit 1000, credit 1100); RM 5,000 refused: "more than the amount due RM 3,840.00"; blank amount paid the RM 3,840.00 left (PAY-003, JE-002) → PAID, RM 0.00 due | Pass | 2026-12-20 | "Blank = pay in full" prompt shows the amount due, which makes paying the rest easy. Screenshot: ivc-uat-03-spring.png |
| UAT-IVC-04 | The officer gives a customer 7 days to pay instead of 30 | Raiyan Takrim | Spring | 5: SO-002, C-002, Syarikat Pejabat Moden, 2520; 12: INV-003, 2 | Due date changes from 30 days to 7 days after the invoice date | Before: invoice date 2026-12-20, due 2027-01-19 (Net 30). After choosing 2 (Net 7): "It is now due on 2026-12-27", Terms: Net 7 | Pass | 2026-12-20 | Due date and terms both shown after the change. Screenshot: ivc-uat-04-spring.png |
| UAT-IVC-05 | The officer reminds a late customer, twice by mistake | Raiyan Takrim | Spring | 5: SO-001, C-001, Kedai Perabot Jaya, 1200; 7: INV-003, blank, 2026-11-01; 9: INV-003; 13; 14; 14 | INV-003 is listed as overdue; first 14 sends its reminder, second sends nothing | INV-003 (due 2026-12-01) listed as overdue, together with seed INV-001 (due 2026-12-18, test run on 2026-12-20); first 14 sent REM-001 for INV-003 (19 days overdue, RM 1,200.00) and REM-002 for INV-001; second 14: "No reminders to send" | Pass | 2026-12-20 | No duplicate reminders on the same day. INV-001 is also reminded because the run date is past its due date, which is correct. Screenshot: ivc-uat-05-spring.png |
| UAT-IVC-06 | The manager checks what is owed, pays part of a vendor bill, then checks again | Raiyan Takrim | Spring | 16; 10: BILL-001, 1800, blank; 16 | Customers owe RM 5,840.00; owed to vendors drops from RM 4,800.00 to RM 3,000.00 | First report: customers owe RM 5,840.00 (C-003), vendors RM 4,800.00 (V-001); PAY-002 RM 1,800.00 on BILL-001 posted JE-001 debit 2000, credit 1000; second report: vendors RM 3,000.00, customers still RM 5,840.00 | Pass | 2026-12-20 | Totals match the payment. Run on 2026-12-20, so C-003's RM 5,840.00 shows under 1-30 days instead of Not Due. Screenshot: ivc-uat-06-spring.png |
| UAT-IVC-07 | A clerk invoices an order, corrects the amount, then cancels the invoice | Raiyan Takrim (pending) | OSGi | `invoicing:newinvoice SO-002 C-002 "Syarikat Pejabat Moden" 2520`; `invoicing:edit INV-003 2400`; `invoicing:cancel INV-003`; `invoicing:list` | Draft created, updated to RM 2,400.00, then CANCELLED with "-" under Due | | | | |
| UAT-IVC-08 | An accounts officer approves an invoice, then tries to change it | Raiyan Takrim (pending) | OSGi | `invoicing:newinvoice SO-001 C-001 "Kedai Perabot Jaya" 1200`; `invoicing:validate INV-003`; `invoicing:edit INV-003 1000` | OPEN and posted to Accounting (debit 1100, credit 4000); the change is refused | | | | |
| UAT-IVC-09 | A customer pays part of an invoice, tries to pay too much, then pays the rest | Raiyan Takrim (pending) | OSGi | `invoicing:pay INV-001 2000`; `invoicing:pay INV-001 5000`; `invoicing:pay INV-001` | PARTIALLY_PAID with RM 3,840.00 due; RM 5,000 refused; then PAID with RM 0.00 due | | | | |
| UAT-IVC-10 | The officer gives a customer 7 days to pay instead of 30 | Raiyan Takrim (pending) | OSGi | `invoicing:newinvoice SO-002 C-002 "Syarikat Pejabat Moden" 2520`; `invoicing:terms`; `invoicing:terms INV-003 2` | Due date changes from 30 days to 7 days after the invoice date | | | | |
| UAT-IVC-11 | The officer reminds a late customer, twice by mistake | Raiyan Takrim (pending) | OSGi | `invoicing:overdue`; `invoicing:remind`; `invoicing:remind` | INV-001 is listed as overdue; the first `remind` sends its reminder, the second sends nothing | | | | |
| UAT-IVC-12 | The manager checks what is owed, pays part of a vendor bill, then checks again | Raiyan Takrim (pending) | OSGi | `invoicing:aging`; `invoicing:pay BILL-001 1800`; `invoicing:aging` | Customers owe RM 5,840.00; owed to vendors drops from RM 4,800.00 to RM 3,000.00 | | | | |
| UAT-IVC-13 | Accounting is switched off for maintenance, then switched on again | Raiyan Takrim (pending) | OSGi | `invoicing:pay INV-001 1000`; `stop 2`; `invoicing:list`; `start 2`; `invoicing:view INV-001` | "Command not found" while Accounting is off; afterwards INV-001 is still PARTIALLY_PAID with its RM 1,000.00 payment | | | | |
