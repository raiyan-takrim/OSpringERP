# Use cases: Invoicing & Payments

Owner: Kristern Lim Yu Xi. Copied from `use-case-description-template.md`.
Spring entry point: main menu `4` (Invoicing & Payments), then the option shown.
OSGi entry points: the `invoicing:` Gogo commands named in each use case.

Business rules were adapted from [deftERP](https://github.com/medbounaga/deftERP) (Apache License 2.0) and
re-engineered as framework-independent components; no deftERP code was copied.

**Actors**

| Actor | Role |
|---|---|
| Accounts Clerk | Lists, views, creates, edits, cancels and validates invoices and bills; sets payment terms; registers payments; sends overdue reminders; views the aging report |
| Accounting module | Secondary actor via `AccountingService`: `postJournalEntry` |
| Sales module | Secondary actor via `InvoicingService`: `createCustomerInvoice`, `findInvoiceBySource`, `outstandingAmount` |
| Procurement module | Secondary actor via `InvoicingService`: `createVendorBill`, `findInvoiceBySource` |

---

## UC-IVC-01 Manage customer invoices and vendor bills

| Field | Description |
|---|---|
| **Use case ID** | UC-IVC-01 |
| **Use case name** | Manage customer invoices and vendor bills |
| **Module / Owner** | Invoicing & Payments / Kristern Lim Yu Xi |
| **Primary actor** | Accounts Clerk |
| **Secondary actors** | Sales and Procurement modules (create invoices and bills from their orders) |
| **Description** | List, view, create, edit and cancel customer invoices and vendor bills. |
| **Pre-conditions** | Create: the order has no active invoice. Edit and cancel: the invoice is DRAFT. |
| **Post-conditions (success)** | Create: new DRAFT saved. Edit: amount, date and due date updated. Cancel: status CANCELLED, record kept. |
| **Post-conditions (failure)** | Nothing saved or changed; error message shown. |
| **Trigger** | Options 1-3 (list), 4 (view), 5-6 (create), 7 (edit), 8 (cancel). |

**Main flow (create)**

1. Clerk chooses customer invoice or vendor bill.
2. Clerk enters the order id, partner id, partner name and amount.
3. System checks that all values are present and the amount is positive.
4. System checks that the order has no active invoice.
5. System saves a DRAFT dated today and due in 30 days, with the next `INV-` or `BILL-` id, and shows it.

**Alternative / exception flows**

- 2a. Amount is not a number with at most 2 decimals: "Invalid amount: ...".
- 3a. Amount is zero or negative: "Amount must be positive (was RM 0.00)".
- 4a. Order already invoiced: "SO-003 already has an invoice".
- View, edit, cancel: unknown id gives "Unknown invoice: INV-999".
- Edit: a blank answer keeps the current value. The invoice date must not be in the future. Only DRAFT can be edited.
- Cancel: only DRAFT, otherwise "INV-001 is OPEN: only DRAFT invoices can be cancelled".

**Business rules:** one active invoice per order; invoices are cancelled, never deleted, so ids are not reused; a
cancelled invoice keeps its original amount, shows "-" as amount due, is not outstanding, and its order can be invoiced again; editing the date keeps the number of
payment days.
**Limitation:** ids and names typed by hand are not checked against Sales or Procurement, because Invoicing must not
call those modules (no dependency cycles, see `docs/api-contracts.md`).
**Includes / extends:** none
**Spring entry point:** `InvoicingMenu` options 1-8 &nbsp;|&nbsp; **OSGi entry point:** `invoicing:list`, `invoices`, `bills`, `view`, `newinvoice`, `newbill`, `edit`, `cancel`

---

## UC-IVC-02 Validate invoice from draft to open

| Field | Description |
|---|---|
| **Use case ID** | UC-IVC-02 |
| **Use case name** | Validate invoice from draft to open |
| **Module / Owner** | Invoicing & Payments / Kristern Lim Yu Xi |
| **Primary actor** | Accounts Clerk |
| **Secondary actors** | Accounting module (posts the journal entry) |
| **Description** | Confirms a draft invoice or bill, records it in the accounts and opens it for payment. |
| **Pre-conditions** | The invoice or bill is DRAFT. |
| **Post-conditions (success)** | Journal entry posted; status OPEN; the invoice can no longer be edited or cancelled. |
| **Post-conditions (failure)** | Nothing posted; the invoice is unchanged; error message shown. |
| **Trigger** | Option 9. |

**Main flow**

1. Clerk enters the invoice or bill id.
2. System checks that it exists and is DRAFT.
3. System posts a balanced journal entry for the full amount to Accounting, dated on the invoice date.
4. System changes the status to OPEN.
5. System shows the journal entry id, the accounts used and the invoice.

**Alternative / exception flows**

- 2a. Unknown id: "Unknown invoice: INV-999".
- 2b. Not DRAFT: "INV-001 is OPEN: only DRAFT invoices can be validated".
- 3a. Accounting refuses the entry, e.g. its month is closed: its error is shown and the invoice stays DRAFT.

**Business rules:** customer invoice = debit Accounts Receivable (1100), credit Sales Revenue (4000); vendor bill =
debit Purchases (5000), credit Accounts Payable (2000); each invoice is posted once.
**Includes / extends:** <<include>> Post journal entry (Accounting)
**Spring entry point:** `InvoicingMenu` option 9 &nbsp;|&nbsp; **OSGi entry point:** `invoicing:validate`

---

## UC-IVC-03 Register full or partial payments

| Field | Description |
|---|---|
| **Use case ID** | UC-IVC-03 |
| **Use case name** | Register full or partial payments |
| **Module / Owner** | Invoicing & Payments / Kristern Lim Yu Xi |
| **Primary actor** | Accounts Clerk |
| **Secondary actors** | Accounting module (posts the journal entry) |
| **Description** | Records money received for an invoice or paid for a bill, in full or in parts. |
| **Pre-conditions** | The invoice or bill is OPEN or PARTIALLY_PAID. |
| **Post-conditions (success)** | Payment saved and posted; amount due reduced; status PARTIALLY_PAID or PAID. |
| **Post-conditions (failure)** | Nothing saved or posted; error message shown. |
| **Trigger** | Option 10. Option 11 lists all payments; option 4 shows the payments of one invoice. |

**Main flow**

1. Clerk enters the invoice or bill id.
2. Clerk enters the amount (blank = pay in full) and the date (blank = today).
3. System checks the status, amount and date.
4. System posts the payment to Accounting.
5. System saves the payment, updates the invoice and shows both.

**Alternative / exception flows**

- 1a. Unknown id: "Unknown invoice: INV-999".
- 3a. Wrong status: "INV-002 is PAID: only OPEN or PARTIALLY_PAID invoices can be paid".
- 3b. Too much: "Payment RM 9,999.00 is more than the amount due RM 5,840.00".
- 3c. Amount zero or negative, or date in the future or before the invoice date: error message.
- 4a. Accounting refuses the entry, e.g. its month is closed: its error is shown and nothing is saved.

**Business rules:** customer payment = debit Cash at Bank (1000), credit Accounts Receivable (1100); vendor payment =
debit Accounts Payable (2000), credit Cash at Bank (1000); no overpayment; payments are never changed or deleted.
**Includes / extends:** <<include>> Post journal entry (Accounting)
**Spring entry point:** `InvoicingMenu` options 10-11 &nbsp;|&nbsp; **OSGi entry point:** `invoicing:pay`, `payments`

---

## UC-IVC-04 Calculate due dates from payment terms

| Field | Description |
|---|---|
| **Use case ID** | UC-IVC-04 |
| **Use case name** | Calculate due dates from payment terms |
| **Module / Owner** | Invoicing & Payments / Kristern Lim Yu Xi |
| **Primary actor** | Accounts Clerk |
| **Secondary actors** | Sales and Procurement modules (their invoices and bills start at Net 30) |
| **Description** | Works out when an invoice or bill must be paid from its payment terms. |
| **Pre-conditions** | The invoice or bill is DRAFT. |
| **Post-conditions (success)** | Due date recalculated and saved. |
| **Post-conditions (failure)** | Due date unchanged; error message shown. |
| **Trigger** | Option 12. Also runs when an invoice is created or its date is edited. |

**Main flow**

1. Clerk enters the invoice or bill id.
2. System lists the terms: Due immediately, Net 7, Net 14, Net 30, Net 60.
3. Clerk chooses the terms.
4. System sets the due date to the invoice date plus the days of the terms.
5. System shows the new due date and the invoice.

**Alternative / exception flows**

- 3a. Choice not in the list: "Unknown payment terms: 9".
- 4a. Unknown id: "Unknown invoice: INV-999".
- 4b. Not DRAFT: "INV-001 is OPEN: only DRAFT invoices can be given new payment terms".

**Business rules:** due date = invoice date + days; new invoices use Net 30; changing the invoice date keeps the terms;
terms are fixed once the invoice is validated.
**Includes / extends:** none
**Spring entry point:** `InvoicingMenu` option 12 &nbsp;|&nbsp; **OSGi entry point:** `invoicing:terms`

---

## UC-IVC-05 Send overdue invoice reminders

| Field | Description |
|---|---|
| **Use case ID** | UC-IVC-05 |
| **Use case name** | Send overdue invoice reminders |
| **Module / Owner** | Invoicing & Payments / Kristern Lim Yu Xi |
| **Primary actor** | Accounts Clerk |
| **Secondary actors** | none |
| **Description** | Finds customer invoices past their due date and sends each customer a reminder. |
| **Pre-conditions** | None. |
| **Post-conditions (success)** | One reminder recorded per overdue invoice; the invoices are unchanged. |
| **Post-conditions (failure)** | Nothing recorded; message shown. |
| **Trigger** | Option 14. Option 13 lists overdue invoices; option 15 lists sent reminders. |

**Main flow**

1. Clerk chooses to send overdue reminders.
2. System finds OPEN and PARTIALLY_PAID customer invoices whose due date has passed.
3. System skips invoices that already got a reminder today.
4. System records a reminder for each remaining invoice.
5. System shows each message, with the days overdue and the amount due.

**Alternative / exception flows**

- 2a. Nothing overdue, or 3a. all reminded today: "No reminders to send: ...".

**Business rules:** overdue = due date before today; at most one reminder per invoice per day; vendor bills are excluded,
because the company owes that money itself.
**Limitation:** sending is simulated: the message is shown on the console and recorded, not emailed.
**Includes / extends:** none
**Spring entry point:** `InvoicingMenu` options 13-15 &nbsp;|&nbsp; **OSGi entry point:** `invoicing:overdue`, `remind`, `reminders`

---

## UC-IVC-06 Generate AR/AP aging report

| Field | Description |
|---|---|
| **Use case ID** | UC-IVC-06 |
| **Use case name** | Generate AR/AP aging report |
| **Module / Owner** | Invoicing & Payments / Kristern Lim Yu Xi |
| **Primary actor** | Accounts Clerk |
| **Secondary actors** | none |
| **Description** | Shows how much customers owe (AR) and how much is owed to vendors (AP), by days overdue. |
| **Pre-conditions** | None. |
| **Post-conditions (success)** | Report shown; nothing is changed. |
| **Post-conditions (failure)** | None (read only). |
| **Trigger** | Option 16. |

**Main flow**

1. Clerk chooses the aging report.
2. System finds OPEN and PARTIALLY_PAID invoices and bills.
3. System groups the amount still due by partner and days overdue as of today.
4. System shows the AR report, then the AP report, each with a total row.

**Alternative / exception flows**

- 2a. Nothing unpaid: "Nothing outstanding."

**Business rules:** groups are not due, 1-30, 31-60, 61-90 and over 90 days overdue; only the amount still due counts;
draft, cancelled and paid invoices are left out.
**Includes / extends:** none
**Spring entry point:** `InvoicingMenu` option 16 &nbsp;|&nbsp; **OSGi entry point:** `invoicing:aging`
