# Use cases: Sales Order Management

Owner: Abdul Rauf Hazim. Copied from `use-case-description-template.md`.
Spring entry point: main menu `1` (Sales Order Management), then the option shown.
OSGi entry points: the `sales:` Gogo commands named in each use case.

**Actors**

| Actor | Role |
|---|---|
| Salesperson | Manages customers and quotations; checks stock availability and credit exposure; confirms orders; generates invoices; processes returns |
| Sales Manager | Reviews pending quotations with discounts above the 10% threshold; approves or rejects discounts |
| Inventory module | Secondary actor via `InventoryService`: `findProduct`, `createDeliveryOrder`, `findDeliveryOrder`, `releaseReservation`, `receiveStock` |
| Invoicing module | Secondary actor via `InvoicingService`: `outstandingAmount`, `findInvoiceBySource`, `createCustomerInvoice` |

**Sales order lifecycle:** `QUOTATION -> CONFIRMED -> DELIVERED -> INVOICED`, or `CANCELLED` (from `QUOTATION` or `CONFIRMED` only).

---

## UC-SAL-01 Manage quotations and sales orders

| Field | Description |
|---|---|
| **Use case ID** | UC-SAL-01 |
| **Use case name** | Manage quotations and sales orders |
| **Module / Owner** | Sales Order Management / Abdul Rauf Hazim |
| **Primary actor** | Salesperson |
| **Secondary actors** | Inventory module (`findProduct`, `releaseReservation`) |
| **Description** | Lists and views sales orders; lists and registers customers; creates, edits, and deletes draft quotations; cancels quotations or confirmed orders (releasing reserved stock); checks real-time product fulfilment against Inventory. |
| **Pre-conditions** | Seed customers and orders loaded; user is in the Sales menu. |
| **Post-conditions (success)** | Customer or quotation created/updated/deleted, or order marked `CANCELLED` with any delivery reservation released. |
| **Post-conditions (failure)** | Nothing changed; error message shown. |
| **Trigger** | Options 1–9 (list, view, customers, add customer, create, edit, delete, cancel, stock check). |

**Main flow (create quotation)**

1. Salesperson enters customer id, one or more product lines (`productId:qty:unitPrice`), and an optional discount percentage.
2. System verifies the customer exists and every product exists in Inventory with no duplicate product lines.
3. System validates positive quantities/prices and discount in `0..50%`.
4. System assigns `NOT_REQUIRED` (0%), `AUTO_APPROVED` (<= 10%), or `PENDING_APPROVAL` (> 10%).
5. System saves the new `QUOTATION` with the next `SO-nnn` id and displays the order summary.

**Alternative / exception flows**

- 2a. Unknown customer or product: `CustomerNotFoundException` / `ProductNotFoundException`.
- 2b. Empty lines or duplicate product: `IllegalArgumentException`; nothing saved.
- Edit (`updateQuotationLine`): only `QUOTATION` orders can be edited; qty `0` removes a line, but the last remaining line cannot be removed.
- Delete (`deleteQuotation`): only `QUOTATION` orders can be hard-deleted (`CONFIRMED` / `INVOICED` rejected).
- Cancel (`cancelOrder`): only `QUOTATION` or `CONFIRMED` orders can be cancelled; if a `DeliveryOrder` was created on confirmation, reserved stock is released via `InventoryService.releaseReservation`.

**Business rules:** Net total = `subtotal - round_half_up(subtotal * discountPercent / 100)`.
**Includes / extends:** `<<include>>` Look up product (Inventory)
**Spring entry point:** `SalesMenu` options 1–9 &nbsp;|&nbsp; **OSGi entry point:** `sales:list`, `view`, `customers`, `addcustomer`, `create`, `edit`, `delete`, `cancel`, `check`

---

## UC-SAL-02 Confirm sales order and generate delivery order

| Field | Description |
|---|---|
| **Use case ID** | UC-SAL-02 |
| **Use case name** | Confirm sales order and generate delivery order |
| **Module / Owner** | Sales Order Management / Abdul Rauf Hazim |
| **Primary actor** | Salesperson |
| **Secondary actors** | Inventory module (`createDeliveryOrder`), Invoicing module (`outstandingAmount`) |
| **Description** | Converts an approved quotation into a confirmed sales order and automatically creates a linked delivery order in Inventory to reserve stock (or back-order any shortage). |
| **Pre-conditions** | Order exists with status `QUOTATION`; any discount > 10% is approved; customer is within credit limit. |
| **Post-conditions (success)** | Order transitions to `CONFIRMED` with `deliveryOrderId` linked; Delivery Order (`DO-nnn`, `READY` or `WAITING`) created in Inventory. |
| **Post-conditions (failure)** | Order remains `QUOTATION`; no Delivery Order created; error message shown. |
| **Trigger** | Option 11. |

**Main flow**

1. Salesperson enters the quotation id.
2. System checks the order exists and has status `QUOTATION`.
3. System checks that discount status is not `PENDING_APPROVAL` or `REJECTED`.
4. System executes **UC-SAL-03** (`checkCreditLimit`).
5. System calls `InventoryService.createDeliveryOrder(orderId, customerId, lines)`.
6. System stores the returned `deliveryOrderId`, changes status to `CONFIRMED`, and shows the confirmation and reservation table.

**Alternative / exception flows**

- 2a. Unknown order or non-quotation status: error; nothing changed.
- 3a. Pending or rejected discount: `DiscountApprovalRequiredException`; Inventory is not called.
- 4a. Credit limit exceeded: `CreditLimitExceededException`; Inventory is not called.
- 5a. Inventory throws an exception: order stays `QUOTATION`.

**Business rules:** Every line reserves as much stock as is available in Inventory; any remaining quantity becomes a back order (`DeliveryStatus.WAITING`).
**Includes / extends:** `<<include>>` Check customer credit limit on confirmation (UC-SAL-03)
**Spring entry point:** `SalesMenu` option 11 &nbsp;|&nbsp; **OSGi entry point:** `sales:confirm`

---

## UC-SAL-03 Check customer credit limit on confirmation

| Field | Description |
|---|---|
| **Use case ID** | UC-SAL-03 |
| **Use case name** | Check customer credit limit on confirmation |
| **Module / Owner** | Sales Order Management / Abdul Rauf Hazim |
| **Primary actor** | Salesperson |
| **Secondary actors** | Invoicing module (`outstandingAmount`) |
| **Description** | Computes a customer's projected credit exposure (`currentOutstanding + orderNetTotal`) against `Customer.creditLimit`, either as a standalone preview or enforced automatically during order confirmation. |
| **Pre-conditions** | Sales order and owning customer exist; Invoicing service is available. |
| **Post-conditions (success)** | Credit check table displayed (or confirmation permitted). |
| **Post-conditions (failure)** | Preview shows `EXCEEDED by RM ...`; confirmation throws `CreditLimitExceededException`. |
| **Trigger** | Option 10, or automatically inside UC-SAL-02 (option 11). |

**Main flow**

1. Actor triggers credit check for a sales order id.
2. System retrieves the sales order and its customer (`creditLimit`).
3. System calls `InvoicingService.outstandingAmount(customerId)`.
4. System computes `projectedTotal = currentOutstanding + order.total()`.
5. System compares `projectedTotal <= creditLimit` and returns `CreditCheckResult`.

**Alternative / exception flows**

- 2a. Unknown order or customer: `SalesOrderNotFoundException` / `CustomerNotFoundException`.
- 5a. `projectedTotal > creditLimit`: marked `withinLimit = false` with `exceededBy = projectedTotal - creditLimit`.

**Business rules:** Uses discounted net order total (`order.total()`), not pre-discount subtotal.
**Includes / extends:** Included by UC-SAL-02
**Spring entry point:** `SalesMenu` option 10 &nbsp;|&nbsp; **OSGi entry point:** `sales:credit`

---

## UC-SAL-04 Invoice sales order

| Field | Description |
|---|---|
| **Use case ID** | UC-SAL-04 |
| **Use case name** | Invoice sales order |
| **Module / Owner** | Sales Order Management / Abdul Rauf Hazim |
| **Primary actor** | Salesperson |
| **Secondary actors** | Invoicing module (`findInvoiceBySource`, `createCustomerInvoice`) |
| **Description** | Generates a draft customer invoice (`INV-nnn`) in Invoicing for a confirmed or delivered sales order and marks the order `INVOICED`. |
| **Pre-conditions** | Sales order is `CONFIRMED` or `DELIVERED` and has no active (non-cancelled) invoice. |
| **Post-conditions (success)** | Draft customer invoice created in Invoicing; sales order transitions to `INVOICED`. |
| **Post-conditions (failure)** | No invoice created; sales order status unchanged; error message shown. |
| **Trigger** | Option 12. |

**Main flow**

1. Salesperson enters the sales order id.
2. System verifies the order exists and has status `CONFIRMED` or `DELIVERED`.
3. System calls `InvoicingService.findInvoiceBySource(orderId)` to ensure no active invoice already exists.
4. System calls `InvoicingService.createCustomerInvoice(orderId, customerId, customerName, order.total())`.
5. System transitions the order to `INVOICED` and prints the created invoice summary.

**Alternative / exception flows**

- 2a. Order is `QUOTATION`, `INVOICED`, or `CANCELLED`: `IllegalStateException`.
- 3a. Active invoice already exists: `IllegalStateException`; Invoicing is not called again.

**Business rules:** Passes customer id + snapshot of customer name so Invoicing never calls Sales back (acyclic architecture).
**Includes / extends:** -
**Spring entry point:** `SalesMenu` option 12 &nbsp;|&nbsp; **OSGi entry point:** `sales:invoice`

---

## UC-SAL-05 Approve discounts above threshold

| Field | Description |
|---|---|
| **Use case ID** | UC-SAL-05 |
| **Use case name** | Approve discounts above threshold |
| **Module / Owner** | Sales Order Management / Abdul Rauf Hazim |
| **Primary actor** | Sales Manager (approve/reject); Salesperson (apply discount) |
| **Secondary actors** | - |
| **Description** | Controls quotation discounts: discounts up to 10% are auto-approved, whereas discounts strictly above 10% (up to 50%) require manager approval before the quotation can be confirmed. |
| **Pre-conditions** | Order exists with status `QUOTATION`. For approval/rejection, `discountStatus` must be `PENDING_APPROVAL`. |
| **Post-conditions (success)** | Discount applied (`AUTO_APPROVED` or `PENDING_APPROVAL`), or pending discount marked `APPROVED` / `REJECTED` with manager name and note/reason. |
| **Post-conditions (failure)** | Quotation unchanged; error message shown. |
| **Trigger** | Options 13–16 (apply discount, list pending, approve, reject). |

**Main flow (manager approval)**

1. Manager lists pending discount approvals (option 14).
2. Manager enters the quotation id, manager name, and optional approval note (or required rejection reason).
3. System validates the order is a `QUOTATION` with `PENDING_APPROVAL` and inputs are non-blank.
4. System updates `discountStatus` to `APPROVED` (unlocking UC-SAL-02 confirmation) or `REJECTED` (requiring discount revision).

**Alternative / exception flows**

- Apply discount < 0% or > 50% or > 2 decimals: `IllegalArgumentException`.
- Apply discount to non-quotation: `IllegalStateException`.
- Approve/reject when status is not `PENDING_APPROVAL`, or with blank manager name / blank rejection reason: error.

**Business rules:** Threshold = `10.00%`; maximum discount = `50.00%`. Re-applying a discount resets any prior decision.
**Includes / extends:** `<<extend>>` Confirm sales order (UC-SAL-02)
**Spring entry point:** `SalesMenu` options 13–16 &nbsp;|&nbsp; **OSGi entry point:** `sales:discount`, `discounts`, `approvediscount`, `rejectdiscount`

---

## UC-SAL-06 Process sales return with stock reversal

| Field | Description |
|---|---|
| **Use case ID** | UC-SAL-06 |
| **Use case name** | Process sales return with stock reversal |
| **Module / Owner** | Sales Order Management / Abdul Rauf Hazim |
| **Primary actor** | Salesperson |
| **Secondary actors** | Inventory module (`findDeliveryOrder`, `receiveStock`) |
| **Description** | Records customer-returned goods against a delivered sales order, reverses stock back into Inventory on-hand quantity, and calculates the proportional refund amount. |
| **Pre-conditions** | Order exists with status `DELIVERED` or `INVOICED`; if the order has a linked delivery order (`deliveryOrderId`), its status in Inventory must be `DELIVERED` (seeded historical orders `SO-003` / `SO-004` with no delivery order count as already delivered); product belongs to the order; return qty <= remaining returnable quantity. |
| **Post-conditions (success)** | Inventory on-hand increased via `receiveStock(productId, qty, orderId)`; `SalesReturn` (`RET-nnn`) recorded with refund amount. |
| **Post-conditions (failure)** | Inventory unchanged; no return recorded; error message shown. |
| **Trigger** | Options 17–18 (process return, list returns). |

**Main flow**

1. Salesperson enters the order id, product id, returned quantity, and return reason.
2. System verifies the order is `DELIVERED` or `INVOICED`, and — if a delivery order is linked — verifies via `InventoryService.findDeliveryOrder` that its status is `DELIVERED`.
3. System checks the product is on the order, calculates `remainingReturnable = orderedQty - alreadyReturnedQty`, and validates `0 < qty <= remainingReturnable`.
4. System calls `InventoryService.receiveStock(productId, qty, orderId)` to reverse stock back into Inventory.
5. System calculates the refund amount (`unitPrice * qty` minus any order discount share), saves `RET-nnn`, and displays the confirmation.

**Alternative / exception flows**

- 2a. Order is `QUOTATION`, `CONFIRMED`, or `CANCELLED`: `IllegalStateException` (unshipped orders should be cancelled instead).
- 2b. Linked delivery order is not `DELIVERED` (e.g. `READY` or `WAITING`): `IllegalStateException` ("goods must be DELIVERED first"); Inventory stock is untouched.
- 3a. Product not on order, blank reason, `qty <= 0`, or `qty > remainingReturnable`: `IllegalArgumentException`.
- 4a. Inventory rejects the stock receipt: nothing is saved.

**Business rules:** Cumulative partial returns across multiple calls cannot exceed the original ordered quantity; refunds reflect any order-level discount.
**Includes / extends:** -
**Spring entry point:** `SalesMenu` options 17–18 &nbsp;|&nbsp; **OSGi entry point:** `sales:returnitem`, `returns`
