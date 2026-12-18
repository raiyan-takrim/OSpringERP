# Test cases: Procurement Management

Owner: Alysha Hannani. Copied from `test-case-template.md`.

- **Spring result:** "Pass" means the JUnit test passed (`.\mvnw.cmd clean install`, 2026-12-14), and the main
  flows were also run by hand in the Spring menu.
- **OSGi result:** not run yet. The Gogo commands for these use cases are a later stage; only `procurement:list` exists.
- **Screenshots:** in `docs/report/screenshots/`, all from one Spring session started from fresh seed data, in the
  order listed in the PR description. "-" = covered by the unit test, no screenshot in the demo set;
  "n/a" = only testable in a unit test.
- **Spring menu path:** main menu `2` (Procurement Management), then the option number shown in Steps.
- **Seed data:** PO-001 (BILLED), PO-002 (DRAFT), PO-003/004/006 (RECEIVED), PO-005 (CONFIRMED, due 2026-12-16);
  PR-001 (SUBMITTED), PR-002 (APPROVED), PR-003 (REJECTED); vendors V-001, V-002, V-003.
- **Unit tests:** `ProcurementServiceImplTest`, with Inventory and Invoicing mocked; "today" = 2026-12-14.

Run the unit tests only:

```powershell
.\mvnw.cmd -pl module-procurement/procurement-core -am test
```

## Module: Procurement Management

### UC-PRO-01 Manage purchase orders

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-PRO-01 | List purchase orders | Seed data loaded | Option 1 | 6 POs, PO-001..PO-006, totals from lines (PO-001 RM 4,800.00) | Pass | Pass (`procurement:list`) | `listReturnsSeedData` | pro-01-spring.png |
| TC-PRO-02 | Vendors and price list | Seed data loaded | Option 16 | 3 vendors; every PO and price refers to a known vendor | Pass | - | `vendors` | - |
| TC-PRO-03 | Create PO | - | Option 3: V-001, P-001 x10, P-003 x4, blank | "Created PO-007 (DRAFT)", total RM 352.00, expected today + 7 | Pass | - | `createPurchaseOrder` | pro-03-spring.png |
| TC-PRO-04 | Create PO (invalid) | - | Option 3: V-999; V-001 + P-002 (not supplied); P-999; same product twice; qty 0; no products | Error message; no PO saved | Pass | - | `createPurchaseOrderInvalid` | pro-04-spring.png |
| TC-PRO-05 | View PO | - | Option 2: PO-005; then PO-999 | PO-005 header and lines, total RM 5,000.00; "Unknown purchase order: PO-999" | Pass | - | `findPurchaseOrder` | - |
| TC-PRO-06 | Edit draft PO | PO-002 DRAFT | Option 4: PO-002, P-002, 300; then P-003, 10; then P-002, 0 | Totals RM 1,500.00, then RM 1,625.00; then only P-003 remains, expected date recalculated | Pass | - | `editDraftPurchaseOrder` | pro-06-spring.png |
| TC-PRO-07 | Edit PO (invalid) | - | Option 4: PO-005 (CONFIRMED); PO-002 P-002 0 (last line); qty -1; P-001 (not supplied by V-002) | Error message; PO-002 unchanged | Pass | - | `editPurchaseOrderInvalid` | - |
| TC-PRO-08 | Delete draft PO | - | Option 5: PO-002; then PO-005; then PO-999 | "Deleted PO-002"; PO-005: "only DRAFT ... can be deleted"; unknown PO error | Pass | - | `deletePurchaseOrder` | pro-08-spring.png |
| TC-PRO-09 | Cancel PO | - | Option 6: PO-005, PO-002; then PO-005 again, PO-003, PO-001 | First two CANCELLED; others: "only DRAFT or CONFIRMED purchase orders can be cancelled" | Pass | - | `cancelPurchaseOrder` | - |

### UC-PRO-02 Confirm purchase order and receive goods

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-PRO-10 | Confirm PO | PO-002 DRAFT | Option 7: PO-002; again PO-002; PO-003; PO-999 | "Confirmed PO-002. Expected delivery: 2026-12-19" (today + 5); then errors | Pass | - | `confirmPurchaseOrder` | pro-10-spring.png |
| TC-PRO-11 | Receive goods (partial) | PO-005 CONFIRMED, 20 chairs | Option 8: PO-005, P-004, 8 | PARTIALLY_RECEIVED, 8 received; Inventory P-004 on hand +8 | Pass | - | `receivePartially` | pro-11-spring.png |
| TC-PRO-12 | Receive goods (complete) | After TC-PRO-11 | Option 8: PO-005, P-004, 12 | RECEIVED, received date = today; on time (due 2026-12-16) | Pass | - | `receiveCompletely` | pro-12-spring.png, pro-12-inventory-spring.png |
| TC-PRO-13 | Receive everything | PO with 2 lines, partly received | Option 8: PO id, blank product | All remaining received; RECEIVED | Pass | - | `receiveAll` | - |
| TC-PRO-14 | Receive goods (invalid) | - | Option 8: PO-002 (DRAFT); PO-003 (RECEIVED); PO-005 + P-001; qty 0; qty 21 | Error, e.g. "Only 12 of P-004 still expected"; stock unchanged | Pass | - | `receiveInvalid` | pro-14-spring.png |
| TC-PRO-15 | Inventory refuses receipt | Inventory throws | (unit test only) | PO unchanged, still cancellable | Pass | - | `inventoryFailureLeavesPoUnchanged` | n/a |

### UC-PRO-03 Create vendor bill from purchase order

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-PRO-16 | Create vendor bill | PO-003 RECEIVED | Option 9: PO-003; then Invoicing > 1 | "Created vendor bill BILL-002"; PO-003 BILLED; BILL-002 RM 3,000.00 in Invoicing list | Pass | - | `createVendorBill` | pro-16-spring.png, pro-16-invoicing-spring.png |
| TC-PRO-17 | Vendor bill (invalid) | - | Option 9: PO-002 (DRAFT), PO-005 (CONFIRMED), PO-001 (BILLED), PO-999 | Errors, e.g. "PO-001 is already billed: BILL-001"; no bill created | Pass | - | `createVendorBillInvalid` | pro-17-spring.png |
| TC-PRO-18 | No duplicate bill | Invoicing already has a bill for the PO | Option 9 twice on the same PO | Second time: "already billed: BILL-..." | Pass | - | `noDuplicateBill` | - |
| TC-PRO-19 | Invoicing refuses bill | Invoicing throws | (unit test only) | PO stays RECEIVED | Pass | - | `invoicingFailureLeavesPoReceived` | n/a |

### UC-PRO-04 Submit and approve purchase requisition

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-PRO-20 | Submit requisition | - | Option 11: P-002, 100, Aiman (Warehouse), Brackets for new racks | "Submitted PR-004 for approval"; option 10 shows it SUBMITTED | Pass | - | `submitRequisition` | pro-20-spring.png, pro-requisitions-spring.png |
| TC-PRO-21 | Submit (invalid) | - | Option 11: P-999; qty 0; blank name / reason | Error; nothing saved | Pass | - | `submitRequisitionInvalid` | - |
| TC-PRO-22 | Approve requisition | PR-001 SUBMITTED | Option 12: PR-001, Farid (Manager) | APPROVED; draft PO from V-002 (cheapest, RM 12.50), 50 x P-003, total RM 625.00 | Pass | - | `approveRequisition` | pro-22-spring.png, pro-requisitions-spring.png |
| TC-PRO-23 | Approve (invalid) | - | Option 12: PR-001 by its requester; PR-002 / PR-003 (decided); PR-999; blank approver | "You cannot approve or reject your own requisition" / "already APPROVED" ...; no PO | Pass | - | `approveRequisitionInvalid` | pro-23-spring.png |
| TC-PRO-24 | Approve without supplier | Product on no price list | (unit test: P-006) | Error "No vendor supplies P-006"; stays SUBMITTED | Pass | - | `approveWithoutSupplier` | n/a |
| TC-PRO-25 | Reject requisition | PR-001 SUBMITTED | Option 13: PR-001, Farid (Manager), No budget this month | REJECTED with the reason; no PO; rejecting again fails | Pass | - | `rejectRequisition` | pro-25-spring.png, pro-requisitions-spring.png |
| TC-PRO-26 | PO from requisition | After TC-PRO-22 | Option 5 on the new PO; then option 6 | Delete refused ("cancel it instead"); cancel works | Pass | - | `poFromRequisitionCannotBeDeleted` | - |

### UC-PRO-05 Generate draft purchase orders for low-stock items

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-PRO-27 | Generate (seed data) | Low stock: P-002, P-005 | Option 14 | PO-007 for V-003: 17 x P-005 (max 20 - available 3), RM 18,700.00; P-002 skipped (open PO-002) | Pass | - | `generateForSeedLowStock` | pro-27-spring.png |
| TC-PRO-28 | Group by vendor | PO-002 cancelled | Option 6 PO-002, then option 14 | One PO per vendor; V-002 gets P-002 and P-003 together | Pass | - | `groupsByVendor` | - |
| TC-PRO-29 | Run twice | After TC-PRO-27 | Option 14 again | "No new purchase orders created"; both products skipped | Pass | - | `idempotent` | pro-29-spring.png |
| TC-PRO-30 | Product without supplier | Low product on no price list | (unit test: P-006) | Skipped: "no vendor supplies it" | Pass | - | `skipsProductWithoutSupplier` | n/a |
| TC-PRO-31 | Nothing low | No low stock | (unit test) | No POs, nothing skipped | Pass | - | `nothingLow` | n/a |

### UC-PRO-06 Rate vendor performance by on-time delivery

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-PRO-32 | Vendor ratings (seed) | Seed data loaded | Option 15 | V-001 100% A; V-002 50%, 2.0 days late, C; V-003 Not rated | Pass | - | `seedRatings` | pro-32-spring.png |
| TC-PRO-33 | Rating after on-time receipt | PO-005 due 2026-12-16 | Option 8 PO-005 (blank product), then option 15 | V-003 1/1 on time, A | Pass | - | `ratingUpdatesAfterReceipt` | pro-33-spring.png |
| TC-PRO-34 | Late delivery | "Today" 2026-12-20 | (unit test) | 1 overdue open PO; after receiving: 0 on time, 4.0 days late, D | Pass | - | `lateDelivery` | n/a |
| TC-PRO-35 | Grade boundaries | - | (unit test) | 90% A, 80% / 75% B, 50% C, 33% D, no history Not rated; unknown vendor error | Pass | - | `gradeBoundaries` | n/a |

---

# User acceptance testing (UAT)

Performed by a team member who is **not** the module owner, acting as the end user. Restart the application
before each scenario so the seed data is fresh.

| UAT ID | Scenario (business language) | Tester | Runtime | Steps | Expected | Actual | Pass/Fail | Date | Comments |
|---|---|---|---|---|---|---|---|---|---|
| UAT-PRO-01 | A purchasing officer orders 10 oak planks and 4 boxes of screws from Timber Supply | | Spring | Procurement > 3: V-001, P-001 10, P-003 4 | Draft PO-007, RM 352.00 | | | | |
| UAT-PRO-02 | The officer confirms the order and the warehouse receives 8 of 20 chairs, then the rest | | Spring | 8: PO-005 P-004 8; 8: PO-005 blank; Inventory > 1 | PARTIALLY_RECEIVED, then RECEIVED; Office Chair on hand 25 -> 45 | | | | |
| UAT-PRO-03 | Accounts creates the vendor bill for a received order and checks it in Invoicing | | Spring | 9: PO-003; Invoicing > 1 | BILL-002 RM 3,000.00 for PO-003 | | | | |
| UAT-PRO-04 | A clerk requests screws; the clerk cannot approve it, the manager can | | Spring | 11: P-003 50; 12 as the clerk; 12 as the manager | Self-approval refused; approved with a draft PO from Besi Kuat (cheapest) | | | | |
| UAT-PRO-05 | The manager re-orders everything that is low on stock, twice by mistake | | Spring | 14; 14 | First: PO for 17 dining tables; second: nothing new | | | | |
| UAT-PRO-06 | The manager compares suppliers before a new order | | Spring | 15 | Timber Supply A, Besi Kuat C, Perabot Nusantara not rated | | | | |
