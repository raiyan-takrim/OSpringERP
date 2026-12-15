# Use cases: Invoicing & Payments

Owner: Kristern Lim Yu Xi. Copied from `use-case-description-template.md`.
Spring entry point: main menu `4` (Invoicing & Payments), then the option shown.
OSGi entry points: only `invoicing:list` so far; the other Gogo commands are a later stage.

Business rules were adapted from [deftERP](https://github.com/medbounaga/deftERP) (Apache License 2.0) and
re-engineered as framework-independent components; no deftERP code was copied.

**Actors**

| Actor | Role |
|---|---|
| Accounts Clerk | Lists, views, creates, edits and cancels invoices and bills |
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
