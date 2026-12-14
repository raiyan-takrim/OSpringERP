# Cross-module API contracts (FROZEN)

These are the only methods one module calls on another. They were decided by the technical lead,
are **frozen**, and already **work**: each has a reference implementation and is exercised end to end by
`erp-spring-app/src/test/java/com/ospringerp/app/CrossModuleContractTest.java`.

That means every owner can build their use cases **now**, independently:

- **Callers** use these methods in their own code and mock them in unit tests (Mockito).
- **Providers** may improve the implementation behind a method (e.g. real payment terms) but must keep
  its signature and the behaviour described here. Breaking a contract fails `CrossModuleContractTest`.
- Everything **not** listed here is the owner's own business: add any methods, records or menus to
  your module freely.

All dependencies are already wired in both runtimes:
the constructors of `SalesServiceImpl`, `ProcurementServiceImpl` and `InvoicingServiceImpl` already receive
the services below (Spring `@Bean` parameters; OSGi `RequiredServices`). Owners only write logic.

## Dependency map (no cycles)

```
Sales ──────┬──> Inventory
            └──> Invoicing ──> Accounting
Procurement ┬──> Inventory
            └──> Invoicing
```

Inventory and Accounting use no other module. Invoicing never calls Sales or Procurement: callers pass
the data it needs (id + name).

In OSGi a module is available only while everything it uses is available. Stopping Accounting therefore
also takes Invoicing, Sales and Procurement offline until it is started again. Stopping Inventory
takes Sales and Procurement offline.

## Shared concepts and ids

| Concept | Owner (record in its `-api`) | Id format | Lookup |
|---|---|---|---|
| Product | Inventory `Product` | `P-001` | `InventoryService.findProduct` |
| Delivery order | Inventory `DeliveryOrder` | `DO-001` | `InventoryService.findDeliveryOrder` |
| Customer | Sales `Customer` (has `creditLimit`) | `C-001` | `SalesService.findCustomer` |
| Sales order | Sales `SalesOrder` | `SO-001` | |
| Vendor | Procurement `Vendor` | `V-001` | `ProcurementService.findVendor` |
| Purchase order | Procurement `PurchaseOrder` | `PO-001` | |
| Customer invoice / vendor bill | Invoicing `Invoice` | `INV-001` / `BILL-001` | `InvoicingService.findInvoiceBySource` |
| Journal entry | Accounting `JournalEntry` | `JE-001` | |

Never copy another module's record into your module. Store its id, plus a copy of the name if you
need to display it.

## Inventory (provider: Goh Haw Yee)

| Method | Called by / for | Behaviour |
|---|---|---|
| `Optional<Product> findProduct(productId)` | Sales, Procurement | Empty if unknown. |
| `List<Product> lowStockProducts()` | Procurement: draft POs for low-stock items | Products with `available() < minQty`. Suggested order qty = `maxQty - available()`. |
| `Product releaseReservation(productId, qty)` | Sales: cancel a confirmed order | Reserved qty decreases. `IllegalArgumentException` if qty ≤ 0 or more than reserved; `ProductNotFoundException` if unknown. |
| `Product receiveStock(productId, qty, sourceDocumentId)` | Procurement: receive goods (`"PO-..."`); Sales: customer return (`"SO-..."`) | On hand increases. `IllegalArgumentException` if qty ≤ 0; `ProductNotFoundException` if unknown. `sourceDocumentId` is kept for stock-movement history. |
| `DeliveryOrder createDeliveryOrder(salesOrderId, customerId, lines)` | Sales: confirm order and generate delivery order | Always creates the order (`DO-...`). Per line it reserves as much as is available; the rest is a back order (`line.backOrderQty()`). Status `READY` if fully reserved, else `WAITING`. Unknown product: `ProductNotFoundException` and nothing is created or reserved. Build lines with `DeliveryLine.of(productId, qty)`. |
| `Optional<DeliveryOrder> findDeliveryOrder(id)` | Sales | Shipping and back-order processing are Inventory's own use cases and change the status to `PARTIALLY_DELIVERED` / `DELIVERED`. |

## Sales (provider: Abdul Rauf Hazim)

| Method | Called by / for | Behaviour |
|---|---|---|
| `Optional<Customer> findCustomer(customerId)` | Any module holding a customer id | Empty if unknown. |

## Procurement (provider: Alysha Hannani)

| Method | Called by / for | Behaviour |
|---|---|---|
| `Optional<Vendor> findVendor(vendorId)` | Any module holding a vendor id | Empty if unknown. |

## Invoicing (provider: Kristern Lim Yu Xi)

| Method | Called by / for | Behaviour |
|---|---|---|
| `Invoice createCustomerInvoice(salesOrderId, customerId, customerName, amount)` | Sales: invoice sales order | New `DRAFT` invoice `INV-...` dated today, due by payment terms (reference: 30 days). `IllegalArgumentException` if amount ≤ 0 or the order already has a (non-cancelled) invoice. |
| `Invoice createVendorBill(purchaseOrderId, vendorId, vendorName, amount)` | Procurement: vendor bill from PO | Same rules; id `BILL-...`. |
| `Optional<Invoice> findInvoiceBySource(sourceDocumentId)` | Sales, Procurement: "already invoiced?" | Non-cancelled invoice/bill for that SO/PO. |
| `Money outstandingAmount(partnerId)` | Sales: credit limit check | Sum of `amountDue()` over the partner's invoices that are not `PAID`/`CANCELLED`. `RM 0.00` if none. Credit check: `outstanding + newOrderTotal <= customer.creditLimit()`. |

Validating an invoice (`DRAFT` → `OPEN`) and registering payments are Invoicing's own use cases.
Each of them posts to Accounting.

## Accounting (provider: Md. Raiyan Takrim)

| Method | Called by / for | Behaviour |
|---|---|---|
| `JournalEntry postJournalEntry(sourceDocumentId, date, description, lines)` | Invoicing: invoice/bill validated, payment registered | Returns entry `JE-...`. `IllegalArgumentException` if < 2 lines, a line has not exactly one positive side, debits ≠ credits, or an account code is unknown. Build lines with `JournalLine.debit(code, amount)` / `JournalLine.credit(code, amount)`. |

Account codes callers may use (`StandardAccounts`, always present in the chart of accounts):

| Event (Invoicing) | Debit | Credit |
|---|---|---|
| Customer invoice validated | `ACCOUNTS_RECEIVABLE` (1100) | `SALES_REVENUE` (4000) |
| Customer payment received | `CASH_AT_BANK` (1000) | `ACCOUNTS_RECEIVABLE` (1100) |
| Vendor bill validated | `PURCHASES` (5000) | `ACCOUNTS_PAYABLE` (2000) |
| Vendor bill paid | `ACCOUNTS_PAYABLE` (2000) | `CASH_AT_BANK` (1000) |

## Changing a contract

Avoid it. If it is truly needed:

1. Open a PR that changes the interface and this file.
2. Get approval from the provider **and** every caller listed above.
3. Update `CrossModuleContractTest`.

Adding a **new** method that only your own module uses never needs approval.
