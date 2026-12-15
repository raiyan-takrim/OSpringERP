# Use cases: Procurement Management

Owner: Alysha Hannani. Copied from `use-case-description-template.md`.
Spring entry point: main menu `2` (Procurement Management), then the option shown.
OSGi entry points: Gogo commands `procurement:<name>` with the same output as Spring; `procurement:usage` lists them all.
Names with spaces or `( )` go in double quotes, e.g. `"Farid (Manager)"`.

**Actors**

| Actor | Role |
|---|---|
| Purchasing Officer | Creates, edits, confirms and cancels purchase orders; creates vendor bills |
| Warehouse Clerk | Receives goods; submits requisitions |
| Requester | Any staff member who submits a purchase requisition |
| Procurement Manager | Approves or rejects requisitions; re-orders low stock; reviews vendor ratings |
| Inventory module | Secondary actor via `InventoryService`: product lookup, `receiveStock`, `lowStockProducts`. In OSGi, Procurement is only available while this service is registered |
| Invoicing module | Secondary actor via `InvoicingService`: `createVendorBill`, `findInvoiceBySource` |

**Purchase order lifecycle:** `DRAFT -> CONFIRMED -> PARTIALLY_RECEIVED -> RECEIVED -> BILLED`, or `CANCELLED`
(from DRAFT or CONFIRMED only).

---

## UC-PRO-01 Manage purchase orders

| Field | Description |
|---|---|
| **Use case ID** | UC-PRO-01 |
| **Use case name** | Manage purchase orders |
| **Module / Owner** | Procurement Management / Alysha Hannani |
| **Primary actor** | Purchasing Officer |
| **Secondary actors** | Inventory module (product names) |
| **Description** | List, view, create, edit, delete and cancel purchase orders. |
| **Pre-conditions** | Vendor exists and sells the products (supplier price list). |
| **Post-conditions (success)** | Create: new DRAFT PO saved. Edit: lines and total updated. Delete: PO removed. Cancel: PO CANCELLED. |
| **Post-conditions (failure)** | Nothing saved or changed; error message shown. |
| **Trigger** | Options 1 (list), 2 (view), 3 (create), 4 (edit), 5 (delete), 6 (cancel); OSGi: `procurement:create V-001 P-001 10 P-003 4` etc. |

**Main flow (create)**

1. Officer enters the vendor id.
2. Officer enters product ids and quantities, then a blank product id to finish.
3. System checks that the vendor exists, that each product exists in Inventory, and that the vendor supplies it.
4. System prices each line from the supplier price list.
5. System sets the expected date to today plus the longest lead time.
6. System saves a DRAFT PO with the next id and shows it.

**Alternative / exception flows**

- 3a. Unknown vendor: "Unknown vendor: V-999".
- 3b. Product not supplied by the vendor: "Vendor V-001 does not supply P-002 (see the supplier price list)".
- 3c. Unknown product, the same product twice, quantity 0 or no products: error, nothing saved.
- Edit: option 4 sets a product's quantity. A new product adds a line, and 0 removes the line. Only DRAFT POs can be edited, and the last line cannot be removed.
- Delete: only DRAFT POs not created from a requisition. A PO from a requisition must be cancelled instead.
- Cancel: only DRAFT or CONFIRMED POs (nothing received yet).

**Business rules:** total = sum of qty x unit price; expected date = order date + longest lead time.
**Includes / extends:** <<include>> Look up product (Inventory)
**Spring entry point:** `ProcurementMenu` options 1-6 &nbsp;|&nbsp; **OSGi entry point:** `procurement:list`, `view`, `create`, `edit`, `delete`, `cancel`

---

## UC-PRO-02 Confirm purchase order and receive goods

| Field | Description |
|---|---|
| **Use case ID** | UC-PRO-02 |
| **Use case name** | Confirm purchase order and receive goods |
| **Module / Owner** | Procurement Management / Alysha Hannani |
| **Primary actor** | Purchasing Officer (confirm), Warehouse Clerk (receive) |
| **Secondary actors** | Inventory module (`receiveStock`) |
| **Description** | Sends a draft PO to the vendor, then records goods as they arrive (fully or partly) and adds them to stock. |
| **Pre-conditions** | Confirm: PO is DRAFT. Receive: PO is CONFIRMED or PARTIALLY_RECEIVED. |
| **Post-conditions (success)** | Confirm: CONFIRMED, expected date = today + lead time. Receive: stock increased in Inventory; PO PARTIALLY_RECEIVED, or RECEIVED with today's date. |
| **Post-conditions (failure)** | PO and stock unchanged; error message shown. |
| **Trigger** | Option 7 (confirm), option 8 (receive goods); OSGi: `procurement:confirm PO-002`, `procurement:receive PO-005 P-004 8` or `procurement:receive PO-005`. |

**Main flow (receive)**

1. Clerk enters the PO id.
2. Clerk enters the product id and the quantity received, or leaves the product blank to receive everything still expected.
3. System checks the PO status, that the product is on the PO, and that 0 < qty <= quantity still expected.
4. System calls `InventoryService.receiveStock(product, qty, PO id)`.
5. System updates the received quantity on the line.
6. If every line is complete, the PO becomes RECEIVED with today as the received date. Otherwise it becomes PARTIALLY_RECEIVED.

**Alternative / exception flows**

- 3a. PO is DRAFT, RECEIVED, BILLED or CANCELLED: "goods can only be received on CONFIRMED or PARTIALLY_RECEIVED purchase orders".
- 3b. Too many: "Only 12 of P-004 still expected on PO-005".
- 4a. Inventory refuses the receipt: the PO stays unchanged.

**Business rules:** the vendor's lead time starts when the PO is confirmed. The received date is used for the vendor rating (UC-PRO-06).
**Includes / extends:** <<include>> Receive stock (Inventory)
**Spring entry point:** `ProcurementMenu` options 7, 8 &nbsp;|&nbsp; **OSGi entry point:** `procurement:confirm`, `procurement:receive`

---

## UC-PRO-03 Create vendor bill from purchase order

| Field | Description |
|---|---|
| **Use case ID** | UC-PRO-03 |
| **Use case name** | Create vendor bill from purchase order |
| **Module / Owner** | Procurement Management / Alysha Hannani |
| **Primary actor** | Purchasing Officer |
| **Secondary actors** | Invoicing module (`findInvoiceBySource`, `createVendorBill`) |
| **Description** | Creates the vendor bill in Invoicing for a fully received PO, for the PO total. |
| **Pre-conditions** | PO is RECEIVED and has no bill yet. |
| **Post-conditions (success)** | DRAFT vendor bill "BILL-..." exists in Invoicing; PO is BILLED. |
| **Post-conditions (failure)** | No bill; PO unchanged; error message shown. |
| **Trigger** | Option 9 / `procurement:bill PO-003`. The bill is also shown when viewing the PO (option 2 / `procurement:view`). |

**Main flow**

1. Officer enters the PO id.
2. System asks Invoicing whether the PO already has a bill.
3. System checks that the PO is RECEIVED.
4. System calls `InvoicingService.createVendorBill(PO id, vendor id, vendor name, PO total)`.
5. System marks the PO BILLED and shows the bill (id, amount, due date).

**Alternative / exception flows**

- 2a. Already billed: "PO-001 is already billed: BILL-001".
- 3a. Not received: "only RECEIVED purchase orders can be billed (receive all goods first)".
- 4a. Invoicing refuses: the PO stays RECEIVED.

**Business rules:** one bill per PO; bill amount = PO total.
**Includes / extends:** <<include>> Create vendor bill (Invoicing)
**Spring entry point:** `ProcurementMenu` option 9 &nbsp;|&nbsp; **OSGi entry point:** `procurement:bill`

---

## UC-PRO-04 Submit and approve purchase requisition

| Field | Description |
|---|---|
| **Use case ID** | UC-PRO-04 |
| **Use case name** | Submit and approve purchase requisition |
| **Module / Owner** | Procurement Management / Alysha Hannani |
| **Primary actor** | Requester (submit), Procurement Manager (approve / reject) |
| **Secondary actors** | Inventory module (product check) |
| **Description** | Staff request a product. A manager approves the request, which creates a draft PO from the cheapest vendor, or rejects it with a reason. |
| **Pre-conditions** | Submit: product exists. Decide: requisition is SUBMITTED. |
| **Post-conditions (success)** | Submit: SUBMITTED. Approve: APPROVED + linked DRAFT PO. Reject: REJECTED with reason. |
| **Post-conditions (failure)** | Requisition unchanged; no PO; error message shown. |
| **Trigger** | Options 10 (list), 11 (submit), 12 (approve), 13 (reject); OSGi: `procurement:approve PR-004 "Farid (Manager)"` etc. |

**Main flow (approve)**

1. Manager enters the requisition id and their name.
2. System checks the requisition is SUBMITTED and the manager is not the requester.
3. System picks the cheapest vendor for the product (tie: shorter lead time).
4. System creates a DRAFT PO for the requested quantity, linked to the requisition.
5. System marks the requisition APPROVED with the manager's name and the PO id.

**Alternative / exception flows**

- 2a. Own requisition: "You cannot approve or reject your own requisition" (segregation of duties).
- 2b. Already decided: "PR-002 is already APPROVED".
- 3a. No vendor supplies the product: "No vendor supplies P-006 ..."; requisition stays SUBMITTED.
- Reject: a reason is required; no PO is created.

**Business rules:** a PO created from a requisition can only be cancelled, not deleted, so the requisition keeps its history.
**Includes / extends:** <<include>> Create purchase order (UC-PRO-01)
**Spring entry point:** `ProcurementMenu` options 10-13 &nbsp;|&nbsp; **OSGi entry point:** `procurement:requisitions`, `submit`, `approve`, `reject`

---

## UC-PRO-05 Generate draft purchase orders for low-stock items

| Field | Description |
|---|---|
| **Use case ID** | UC-PRO-05 |
| **Use case name** | Generate draft purchase orders for low-stock items |
| **Module / Owner** | Procurement Management / Alysha Hannani |
| **Primary actor** | Procurement Manager |
| **Secondary actors** | Inventory module (`lowStockProducts`) |
| **Description** | Creates draft POs that bring every low-stock product back to its max level. |
| **Pre-conditions** | Some products are below their min level. |
| **Post-conditions (success)** | One DRAFT PO per vendor; skipped products listed with the reason. |
| **Post-conditions (failure)** | Nothing to order: "No new purchase orders created". |
| **Trigger** | Option 14 / `procurement:reorder`. |

**Main flow**

1. Manager chooses "Generate draft purchase orders for low-stock items".
2. System asks Inventory for low-stock products (available < min).
3. For each, system calculates qty = max - available and picks the cheapest vendor.
4. System groups the products by vendor and creates one DRAFT PO per vendor.
5. System shows the new POs and the skipped products.

**Alternative / exception flows**

- 3a. Product already on an open PO (DRAFT, CONFIRMED, PARTIALLY_RECEIVED): skipped, so running this twice never orders twice.
- 3b. No vendor supplies the product: skipped with "no vendor supplies it".
- 3c. Max level not above available: skipped.

**Business rules:** re-order quantity = max - available; cheapest vendor (tie: shorter lead time).
**Includes / extends:** <<include>> Create purchase order (UC-PRO-01)
**Spring entry point:** `ProcurementMenu` option 14 &nbsp;|&nbsp; **OSGi entry point:** `procurement:reorder`

---

## UC-PRO-06 Rate vendor performance by on-time delivery

| Field | Description |
|---|---|
| **Use case ID** | UC-PRO-06 |
| **Use case name** | Rate vendor performance by on-time delivery |
| **Module / Owner** | Procurement Management / Alysha Hannani |
| **Primary actor** | Procurement Manager |
| **Secondary actors** | - |
| **Description** | Shows each vendor's on-time delivery record and a grade, to help choose suppliers. |
| **Pre-conditions** | Vendors exist. |
| **Post-conditions (success)** | Rating table shown (read only). |
| **Post-conditions (failure)** | - |
| **Trigger** | Option 15 / `procurement:ratings`. |

**Main flow**

1. Manager chooses "Vendor performance ratings".
2. For each vendor, system takes its fully received POs (RECEIVED or BILLED).
3. System counts on-time POs (received on or before the expected date), the average days late, and the overdue open POs.
4. System grades the vendor and shows the table.

**Alternative / exception flows**

- 2a. No received POs yet: "Not rated".

**Business rules:** grade A >= 90% on time, B >= 75%, C >= 50%, D below 50%. On-time POs count as 0 days late.
**Includes / extends:** -
**Spring entry point:** `ProcurementMenu` option 15 &nbsp;|&nbsp; **OSGi entry point:** `procurement:ratings`
