# Use cases: Invoicing & Payments

Owner: Kristern Lim Yu Xi. Copied from `use-case-description-template.md`.
Spring entry point: main menu `4` (Invoicing & Payments), then the option shown.
OSGi entry points: only `invoicing:list` so far; the other Gogo commands are a later stage.

Business rules were adapted from [deftERP](https://github.com/medbounaga/deftERP) (Apache License 2.0) and
re-engineered as framework-independent components; no deftERP code was copied.

**Actors**

| Actor | Role |
|---|---|
| Accounts Clerk | Lists, views, creates, edits, cancels and validates invoices and bills |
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
**Spring entry point:** `InvoicingMenu` options 1-8 &nbsp;|&nbsp; **OSGi entry point:** `invoicing:list` (list only)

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
- 3a. Accounting refuses the entry: its error is shown and the invoice stays DRAFT.

**Business rules:** customer invoice = debit Accounts Receivable (1100), credit Sales Revenue (4000); vendor bill =
debit Purchases (5000), credit Accounts Payable (2000); each invoice is posted once.
**Includes / extends:** <<include>> Post journal entry (Accounting)
**Spring entry point:** `InvoicingMenu` option 9 &nbsp;|&nbsp; **OSGi entry point:** none yet
