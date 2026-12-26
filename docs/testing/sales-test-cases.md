# Test cases: Sales Order Management

Owner: Abdul Rauf Hazim. Copied from `test-case-template.md`.

- **Spring result:** "Pass" means the JUnit test passed (`.\mvnw.cmd clean install`, 2026-12-16), and the main flows and
  errors were also run through the Spring menu.
- **OSGi result:** only `sales:list` and `sales:check` exist so far; the other Gogo commands are a later stage.
  "-" = not run yet.
- **Screenshots:** in `docs/report/screenshots/` as `sal-<nn>-spring.png`. "n/a" = only testable in a unit test.
- **Spring menu path:** main menu `1` (Sales Order Management), then the option number shown in Steps.
- **Seed data:** Customers `C-001` (limit RM 10,000), `C-002` (limit RM 20,000), `C-003` (limit RM 50,000);
  Orders `SO-001` (QUOTATION, RM 3,700), `SO-002` (CONFIRMED, RM 2,520), `SO-003` (INVOICED, RM 5,840),
  `SO-004` (INVOICED, RM 1,850), `SO-005` (QUOTATION, RM 11,100 — exceeds C-001 credit limit),
  `SO-006` (QUOTATION, 15% discount PENDING_APPROVAL, net RM 3,570).
- **Unit tests:** `SalesServiceImplTest` and `SalesInputAndViewTest`, with Inventory and Invoicing mocked; "today" = `2026-12-16`.

Run the unit tests only:

```powershell
.\mvnw.cmd -pl module-sales/sales-core -am test
```

## Module: Sales Order Management

### UC-SAL-01 Manage quotations, sales orders & customers

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-SAL-01 | List sales orders | Seed data loaded | Option 1 | 6 orders (`SO-001`..`SO-006`) with totals (`SO-001` RM 3,700.00, `SO-006` RM 3,570.00) | Pass | Pass (`sales:list`) | `listOrders` | sal-01-spring.png |
| TC-SAL-02 | Check fulfilment (enough) | P-005 available 3 | Option 9: `P-005`, `3` | "CAN fulfil" | Pass | Pass (`sales:check`) | `canFulfilEnoughStock` | sal-02-spring.png |
| TC-SAL-03 | Check fulfilment (shortage) | P-005 available 3 | Option 9: `P-005`, `4` | "CANNOT fulfil (short by 1)" | Pass | Pass (`sales:check`) | `canFulfilInsufficient` | sal-03-spring.png |
| TC-SAL-04 | Check fulfilment (unknown product) | - | Option 9: `P-999`, `1` | "ERROR: Unknown product: P-999" | Pass | - | `canFulfilUnknownProduct` | - |
| TC-SAL-05 | Check fulfilment (qty <= 0) | - | Option 9: `P-005`, `0` | "ERROR: Quantity must be greater than 0"; Inventory not called | Pass | - | `canFulfilRejectsNonPositive` | - |
| TC-SAL-06 | List & find customers | Seed data loaded | Option 3 | 3 customers (`C-001`..`C-003`); `C-999` empty | Pass | - | `customers` | sal-06-spring.png |
| TC-SAL-07 | Add customer (valid & invalid) | Seed data loaded | Option 4: `Perabot Indah Sdn Bhd`, `15000.00`; blank / `-1` | Created `C-004` (RM 15,000.00); invalid inputs rejected | Pass | - | `addCustomer` | sal-07-spring.png |
| TC-SAL-08 | Create quotation | C-004 exists | Option 5: `C-004`, `P-004:2:420.00`, blank, `5` | Created `SO-007` (QUOTATION, AUTO_APPROVED 5%, net RM 798.00) | Pass | - | `createQuotation` | sal-08-spring.png |
| TC-SAL-09 | Create quotation (invalid) | - | Unknown customer/product, empty lines, duplicate product, discount < 0 or > 50 | Error shown; nothing saved | Pass | - | `createQuotationInvalid` | - |
| TC-SAL-10 | Edit quotation line | SO-007 QUOTATION | Option 6: `SO-007`, `P-004`, `3`, blank | Updated `SO-007` qty to 3, net RM 1,197.00; adding & qty 0 removal work | Pass | - | `updateQuotationLine` | sal-10-spring.png |
| TC-SAL-11 | Edit quotation line (invalid) | - | Confirmed `SO-002`, removing last line, negative qty, missing price on new product | Error shown; quotation unchanged | Pass | - | `updateQuotationLineInvalid` | - |
| TC-SAL-12 | Delete draft quotation | SO-005 QUOTATION | Option 7: `SO-005`; also try `SO-002` / `SO-003` | "Deleted quotation SO-005."; non-quotations refused | Pass | - | `deleteQuotation` | sal-12-spring.png |
| TC-SAL-13 | Cancel order & release stock | SO-001 confirmed (`DO-002`) | Option 8: `SO-001` | `SO-001` CANCELLED; 2 units of `P-005` released in Inventory; `SO-003` refused | Pass | - | `cancelOrderReleasesReservation` | sal-13-spring.png |

### UC-SAL-02 & UC-SAL-03 Confirm order, delivery order & credit limit check

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-SAL-14 | Preview credit limit check | Seed data loaded | Option 10: `SO-005` | Credit limit RM 10,000.00, order RM 11,100.00 -> `EXCEEDED by RM 1,100.00` | Pass | - | `checkCreditLimit` | sal-14-spring.png |
| TC-SAL-15 | Confirm quotation & create DO | SO-001 QUOTATION | Option 11: `SO-001` | Status `CONFIRMED`, Delivery Order `DO-xxx [READY]`, stock reserved in Inventory | Pass | - | `confirmOrderSuccess` | sal-15-spring.png |
| TC-SAL-16 | Confirm blocked by credit limit | SO-005 exceeds C-001 limit | Option 11: `SO-005` | "ERROR: Credit limit exceeded ... by RM 1,100.00"; stays `QUOTATION`; no DO created | Pass | - | `confirmOrderBlockedByCreditLimit` | sal-16-spring.png |
| TC-SAL-17 | Confirm blocked by unapproved discount | SO-006 PENDING_APPROVAL | Option 11: `SO-006` | "ERROR: SO-006 has a 15.00% discount above the 10.00% threshold awaiting manager approval" | Pass | - | `confirmOrderBlockedByPendingDiscount` | sal-17-spring.png |
| TC-SAL-18 | Confirm invalid status / Inventory error | - | Confirm `SO-002` (CONFIRMED) or `SO-999`; mock Inventory failure | Error shown; order state unchanged | Pass | - | `confirmOrderInvalidStatusAndInventoryFailure` | n/a |

### UC-SAL-04 Invoice sales order

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-SAL-19 | Invoice confirmed sales order | SO-002 CONFIRMED | Option 12: `SO-002` | Created `INV-003 (DRAFT)` for RM 2,520.00 in Invoicing; `SO-002` becomes `INVOICED` | Pass | - | `invoiceOrderSuccess` | sal-19-spring.png |
| TC-SAL-20 | Invoice invalid / duplicate order | - | Invoice `SO-001` (QUOTATION), `SO-003` (INVOICED), or order with active invoice | Error shown; no duplicate invoice created | Pass | - | `invoiceOrderInvalid` | - |

### UC-SAL-05 Approve discounts above threshold

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-SAL-21 | Apply discount (<= 10% vs > 10%) | SO-001 QUOTATION | Option 13: `SO-001`, `12` then `5` | 12% -> `PENDING_APPROVAL` (net RM 3,256.00); 5% -> `AUTO_APPROVED` (net RM 3,515.00) | Pass | - | `applyDiscountThreshold` | sal-21-spring.png |
| TC-SAL-22 | List & approve pending discount, then confirm | SO-006 PENDING_APPROVAL | Option 14, then 15: `SO-006`, `Puan Lina`, note; then 11: `SO-006` | Approved -> confirmed (`DO-001 [READY]`, 10 x P-004 reserved in Inventory) | Pass | - | `approveDiscountAndConfirm` | sal-22-spring.png |
| TC-SAL-23 | Reject discount & invalid discount inputs | SO-001 PENDING_APPROVAL | Option 16: `SO-001`, `Puan Lina`, `Margin too low`; also `-5%`, `50.01%`, non-quotation | Marked `REJECTED`; invalid rates/decisions rejected | Pass | - | `discountInvalidCases` | sal-23-spring.png |

### UC-SAL-06 Process sales return with stock reversal

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-SAL-24 | Process sales return & restock Inventory | SO-003 INVOICED (10 x P-004 @ RM 399) | Option 17: `SO-003`, `P-004`, `2`, `Scratched armrests`; then 18: blank | `RET-001` recorded, refund RM 798.00; Inventory `P-004` on-hand increases 25 -> 27 | Pass | - | `processReturnSuccess` | sal-24-spring.png |
| TC-SAL-25 | Discounted order return refund | Invoiced SO-006 (15% discount) | (unit test only) Return 2 x `P-004` | Refund RM 714.00 (2 x RM 420 minus 15%) | Pass | - | `processReturnAppliesDiscount` | n/a |
| TC-SAL-26 | Return invalid / over-return | SO-004 has 1 x P-005 | Return on `SO-001` / `SO-002`, qty 0, blank reason, unpurchased product, or returning 2nd unit on `SO-004` | Error shown; Inventory untouched | Pass | - | `processReturnInvalid` | - |
| TC-SAL-30 | Return refused when delivery order not DELIVERED | Confirm `SO-001` (`DO-001` READY), invoice `SO-001` | Option 11: `SO-001`; Option 12: `SO-001`; Option 17: `SO-001`, `P-005`, `2`, `Not shipped` | "ERROR: SO-001 cannot be returned because delivery order DO-001 is READY (goods must be DELIVERED first)"; `P-005` on-hand stays 5 | Pass | - | `processReturnRejectedWhenDeliveryNotDelivered` | sal-30-spring.png |

### Shared input parsing & view rendering

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-SAL-27 | Parse valid money, percent & line text | - | (unit test only) | `RM 1,850.00`, `12.5%`, `P-004:6:420.00` parsed cleanly | Pass | - | `SalesInputAndViewTest.parsesValidInputs` | n/a |
| TC-SAL-28 | Reject malformed user inputs | - | (unit test only) | Friendly `IllegalArgumentException` messages | Pass | - | `SalesInputAndViewTest.rejectsInvalidInputs` | n/a |
| TC-SAL-29 | Render orders & credit check views | Seed data | (unit test only) | Tables show expected order ids, statuses & exceeded credit | Pass | - | `SalesInputAndViewTest.rendersViews` | n/a |

---

# User acceptance testing (UAT)

Performed by a team member who is **not** the module owner, acting as the end user. Restart the application
before each scenario so the seed data is fresh. Steps start in the Sales menu (main menu option `1`):
`5: C-004, P-004:2:420` means choose option 5, then type each value. "blank" = just press Enter.

| UAT ID | Scenario (business language) | Tester | Runtime | Steps | Expected | Actual | Pass/Fail | Date | Comments |
|---|---|---|---|---|---|---|---|---|---|
| UAT-SAL-01 | A salesperson registers a new customer and drafts a quotation for 2 office chairs with a 5% discount, then edits qty to 3 | Kristern Lim Yu Xi | Spring | 4: `Perabot Indah Sdn Bhd`, `15000`; 5: `C-004`, `P-004:2:420`, blank, `5`; 6: `SO-007`, `P-004`, `3`, blank | `C-004` added; `SO-007` created (RM 798.00, AUTO_APPROVED) and updated to RM 1,197.00 | As expected | Pass | 2026-12-19 | |
| UAT-SAL-02 | A salesperson confirms SO-001 to reserve dining tables, then cancels it when the customer backs out | Kristern Lim Yu Xi | Spring | 11: `SO-001`; back -> 3 (Inventory) -> 1; back -> 1 (Sales) -> 8: `SO-001`; back -> 3 -> 1 | Confirm creates `DO-001 [READY]` and reserves 2 x P-005 (available 3 -> 1); cancel releases reservation back to available 3 | As expected | Pass | 2026-12-19 | |
| UAT-SAL-03 | A salesperson checks credit on a large quotation (SO-005) and tries to confirm it | Kristern Lim Yu Xi | Spring | 10: `SO-005`; 11: `SO-005` | Credit check shows EXCEEDED by RM 1,100.00; confirm is refused and SO-005 stays QUOTATION | As expected | Pass | 2026-12-19 | |
| UAT-SAL-04 | A salesperson invoices confirmed order SO-002 and verifies the draft invoice appears in Invoicing | Kristern Lim Yu Xi | Spring | 12: `SO-002`; back -> 4 (Invoicing) -> 1 | `INV-003 (DRAFT)` created for RM 2,520.00; SO-002 becomes INVOICED | As expected | Pass | 2026-12-19 | |
| UAT-SAL-05 | A salesperson tries to confirm a 15%-discounted quotation (SO-006); manager approves it, then confirmation succeeds | Kristern Lim Yu Xi | Spring | 11: `SO-006`; 14; 15: `SO-006`, `Puan Lina`, `Bulk buyer`; 11: `SO-006`; back -> 3 -> 1 | First confirm blocked; after approval, confirmed with `DO-001 [READY]` and P-004 reserved increases 4 -> 14 | As expected | Pass | 2026-12-19 | |
| UAT-SAL-06 | Hotel Seri Pantai returns 2 scratched office chairs from SO-003 and stock is reversed in Inventory | Kristern Lim Yu Xi | Spring | 17: `SO-003`, `P-004`, `2`, `Scratched armrests`; 18: blank; back -> 3 -> 1 | `RET-001` recorded (refund RM 798.00); P-004 on hand increases 25 -> 27 | As expected | Pass | 2026-12-19 | |
