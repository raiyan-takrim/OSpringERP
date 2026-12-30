# Test cases: Procurement Management

Owner: Alysha Hannani. Copied from `test-case-template.md`.

- **Spring result:** "Pass" means the JUnit test passed (`.\mvnw.cmd clean install`, 2026-12-14), and the main
  flows were also run by hand in the Spring menu.
- **OSGi result:** "Pass" means the Gogo command was run in the OSGi runtime (`java -jar erp-osgi-runtime/target/erp-osgi-runtime.jar`,
  2026-12-15) and printed the expected result. A full 24-action session printed output identical to the Spring menu.
  Run `procurement:usage` to list all commands. Put names with spaces or `( )` in double quotes.
- **Screenshots:** in `docs/report/screenshots/`: `*-spring.png` from one Spring session and `*-osgi.png` from one OSGi
  session, each started from fresh seed data, in the order listed in the PR description. "-" = covered by the unit test, no screenshot in the demo set;
  "n/a" = only testable in a unit test.
- **Spring menu path:** main menu `2` (Procurement Management), then the option number shown in Steps.
  The matching Gogo command follows "OSGi:".
- **Seed data:** PO-001 (BILLED), PO-002 (DRAFT), PO-003/004/006 (RECEIVED), PO-005 (CONFIRMED, due 2026-12-16);
  PR-001 (SUBMITTED), PR-002 (APPROVED), PR-003 (REJECTED); vendors V-001, V-002, V-003.
- **Dates:** the app uses the real date. PO-005 is due 2026-12-16, so from 2026-12-17 it is overdue and receiving it
  counts as a late delivery (V-003 is rated D - Poor instead of A - Excellent). Unit tests use a fixed date.
- **Unit tests:** `ProcurementServiceImplTest`, with Inventory and Invoicing mocked; "today" = 2026-12-14.

Run the unit tests only (core: TC-PRO-01..35, Gogo commands: TC-PRO-36..45):

```powershell
.\mvnw.cmd -pl module-procurement/procurement-osgi -am test
```

## Module: Procurement Management

### UC-PRO-01 Manage purchase orders

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-PRO-01 | List purchase orders | Seed data loaded | Option 1 / OSGi: `procurement:list` | 6 POs, PO-001..PO-006, totals from lines (PO-001 RM 4,800.00) | Pass | Pass | `listReturnsSeedData` | pro-01-spring.png, pro-01-osgi.png |
| TC-PRO-02 | Vendors and price list | Seed data loaded | Option 16 / OSGi: `procurement:vendors` | 3 vendors; every PO and price refers to a known vendor | Pass | Pass | `vendors` | - |
| TC-PRO-03 | Create PO | - | Option 3: V-001, P-001 x10, P-003 x4, blank / OSGi: `procurement:create V-001 P-001 10 P-003 4` | "Created PO-007 (DRAFT)", total RM 352.00, expected today + 7 | Pass | Pass | `createPurchaseOrder` | pro-03-spring.png, pro-03-osgi.png |
| TC-PRO-04 | Create PO (invalid) | - | Option 3: V-999; V-001 + P-002 (not supplied); P-999; same product twice; qty 0; no products / OSGi: `procurement:create V-999 P-001 1`; `... V-001 P-002 5`; `... V-001 P-999 1`; `... V-001 P-001 1 P-001 2`; `... V-001 P-001 0` | Error message; no PO saved | Pass | Pass | `createPurchaseOrderInvalid` | pro-04-spring.png, pro-04-osgi.png |
| TC-PRO-05 | View PO | - | Option 2: PO-005; then PO-999 / OSGi: `procurement:view PO-005`; `procurement:view PO-999` | PO-005 header and lines, total RM 5,000.00; "Unknown purchase order: PO-999" | Pass | Pass | `findPurchaseOrder` | - |
| TC-PRO-06 | Edit draft PO | PO-002 DRAFT | Option 4: PO-002, P-002, 300; then P-003, 10; then P-002, 0 / OSGi: `procurement:edit PO-002 P-002 300`; `... P-003 10`; `... P-002 0` | Totals RM 1,500.00, then RM 1,625.00; then only P-003 remains, expected date recalculated | Pass | Pass | `editDraftPurchaseOrder` | pro-06-spring.png, pro-06-osgi.png |
| TC-PRO-07 | Edit PO (invalid) | - | Option 4: PO-005 (CONFIRMED); PO-002 P-002 0 (last line); qty -1; P-001 (not supplied by V-002) / OSGi: `procurement:edit PO-005 P-004 5`; last line `... 0`; `... P-002 -1`; `... PO-002 P-001 5` | Error message; PO-002 unchanged | Pass | Pass | `editPurchaseOrderInvalid` | - |
| TC-PRO-08 | Delete draft PO | - | Option 5: PO-002; then PO-005; then PO-999 / OSGi: `procurement:delete PO-002`; `... PO-005`; `... PO-999` | "Deleted PO-002"; PO-005: "only DRAFT ... can be deleted"; unknown PO error | Pass | Pass | `deletePurchaseOrder` | pro-08-spring.png, pro-08-osgi.png |
| TC-PRO-09 | Cancel PO | - | Option 6: PO-005, PO-002; then PO-005 again, PO-003, PO-001 / OSGi: `procurement:cancel PO-005`; `... PO-002`; again; `... PO-003`; `... PO-001` | First two CANCELLED; others: "only DRAFT or CONFIRMED purchase orders can be cancelled" | Pass | Pass | `cancelPurchaseOrder` | - |

### UC-PRO-02 Confirm purchase order and receive goods

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-PRO-10 | Confirm PO | PO-002 DRAFT | Option 7: PO-002; again PO-002; PO-003; PO-999 / OSGi: `procurement:confirm PO-002`; again; `... PO-003`; `... PO-999` | "Confirmed PO-002. Expected delivery: 2026-12-19" (today + 5); then errors | Pass | Pass | `confirmPurchaseOrder` | pro-10-spring.png, pro-10-osgi.png |
| TC-PRO-11 | Receive goods (partial) | PO-005 CONFIRMED, 20 chairs | Option 8: PO-005, P-004, 8 / OSGi: `procurement:receive PO-005 P-004 8` | PARTIALLY_RECEIVED, 8 received; Inventory P-004 on hand +8 | Pass | Pass | `receivePartially` | pro-11-spring.png, pro-11-osgi.png |
| TC-PRO-12 | Receive goods (complete) | After TC-PRO-11 | Option 8: PO-005, P-004, 12 / OSGi: `procurement:receive PO-005 P-004 12`; `inventory:products` | RECEIVED, received date = today; on time if today is 2026-12-16 or earlier, otherwise late | Pass | Pass | `receiveCompletely` | pro-12-spring.png, pro-12-inventory-spring.png, pro-12-osgi.png, pro-12-inventory-osgi.png |
| TC-PRO-13 | Receive everything | PO with 2 lines, partly received | Option 8: PO id, blank product / OSGi: `procurement:receive <PO id>` (no product = everything) | All remaining received; RECEIVED | Pass | Pass | `receiveAll` | - |
| TC-PRO-14 | Receive goods (invalid) | - | Option 8: PO-002 (DRAFT); PO-003 (RECEIVED); PO-005 + P-001; qty 0; qty 21 / OSGi: `procurement:receive PO-002 P-002 10`; `... PO-003 P-001 1`; `... PO-005 P-001 1`; `... P-004 0`; `... P-004 21` | Error, e.g. "Only 12 of P-004 still expected"; stock unchanged | Pass | Pass | `receiveInvalid` | pro-14-spring.png, pro-14-osgi.png |
| TC-PRO-15 | Inventory refuses receipt | Inventory throws | (unit test only) | PO unchanged, still cancellable | Pass | n/a | `inventoryFailureLeavesPoUnchanged` | n/a |

### UC-PRO-03 Create vendor bill from purchase order

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-PRO-16 | Create vendor bill | PO-003 RECEIVED | Option 9: PO-003; then Invoicing > 1 / OSGi: `procurement:bill PO-003`; `invoicing:list` | "Created vendor bill BILL-002"; PO-003 BILLED; BILL-002 RM 3,000.00 in Invoicing list | Pass | Pass | `createVendorBill` | pro-16-spring.png, pro-16-invoicing-spring.png, pro-16-osgi.png, pro-16-invoicing-osgi.png |
| TC-PRO-17 | Vendor bill (invalid) | - | Option 9: PO-002 (DRAFT), PO-005 (CONFIRMED), PO-001 (BILLED), PO-999 / OSGi: `procurement:bill PO-002`; `... PO-005`; `... PO-001`; `... PO-999` | Errors, e.g. "PO-001 is already billed: BILL-001"; no bill created | Pass | Pass | `createVendorBillInvalid` | pro-17-spring.png, pro-17-osgi.png |
| TC-PRO-18 | No duplicate bill | Invoicing already has a bill for the PO | Option 9 twice on the same PO / OSGi: `procurement:bill PO-004` twice | Second time: "already billed: BILL-..." | Pass | Pass | `noDuplicateBill` | - |
| TC-PRO-19 | Invoicing refuses bill | Invoicing throws | (unit test only) | PO stays RECEIVED | Pass | n/a | `invoicingFailureLeavesPoReceived` | n/a |

### UC-PRO-04 Submit and approve purchase requisition

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-PRO-20 | Submit requisition | - | Option 11: P-002, 100, Aiman (Warehouse), Brackets for new racks / OSGi: `procurement:submit P-002 100 "Aiman (Warehouse)" "Brackets for new racks"` | "Submitted PR-004 for approval"; option 10 shows it SUBMITTED | Pass | Pass | `submitRequisition` | pro-20-spring.png, pro-requisitions-spring.png, pro-20-osgi.png, pro-requisitions-osgi.png |
| TC-PRO-21 | Submit (invalid) | - | Option 11: P-999; qty 0; blank name / reason / OSGi: `procurement:submit P-999 5 Aiman x`; qty `0`; name `" "`; reason `""` | Error; nothing saved | Pass | Pass | `submitRequisitionInvalid` | - |
| TC-PRO-22 | Approve requisition | PR-001 SUBMITTED | Option 12: PR-001, Farid (Manager) / OSGi: `procurement:approve PR-001 "Farid (Manager)"` | APPROVED; draft PO from V-002 (cheapest, RM 12.50), 50 x P-003, total RM 625.00 | Pass | Pass | `approveRequisition` | pro-22-spring.png, pro-requisitions-spring.png, pro-22-osgi.png, pro-requisitions-osgi.png |
| TC-PRO-23 | Approve (invalid) | - | Option 12: PR-001 by its requester; PR-002 / PR-003 (decided); PR-999; blank approver / OSGi: `procurement:approve PR-001 "Aiman (Warehouse)"`; `... PR-002`; `... PR-003`; `... PR-999`; approver `" "` | "You cannot approve or reject your own requisition" / "already APPROVED" ...; no PO | Pass | Pass | `approveRequisitionInvalid` | pro-23-spring.png, pro-23-osgi.png |
| TC-PRO-24 | Approve without supplier | Product on no price list | (unit test: P-006) | Error "No vendor supplies P-006"; stays SUBMITTED | Pass | n/a | `approveWithoutSupplier` | n/a |
| TC-PRO-25 | Reject requisition | PR-001 SUBMITTED | Option 13: PR-001, Farid (Manager), No budget this month / OSGi: `procurement:reject PR-001 "Farid (Manager)" "No budget this month"` | REJECTED with the reason; no PO; rejecting again fails | Pass | Pass | `rejectRequisition` | pro-25-spring.png, pro-requisitions-spring.png, pro-25-osgi.png, pro-requisitions-osgi.png |
| TC-PRO-26 | PO from requisition | After TC-PRO-22 | Option 5 on the new PO; then option 6 / OSGi: `procurement:delete` / `procurement:cancel` on the new PO | Delete refused ("cancel it instead"); cancel works | Pass | Pass | `poFromRequisitionCannotBeDeleted` | - |

### UC-PRO-05 Generate draft purchase orders for low-stock items

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-PRO-27 | Generate (seed data) | Low stock: P-002, P-005 | Option 14 / OSGi: `procurement:reorder` | PO-007 for V-003: 17 x P-005 (max 20 - available 3), RM 18,700.00; P-002 skipped (open PO-002) | Pass | Pass | `generateForSeedLowStock` | pro-27-spring.png, pro-27-osgi.png |
| TC-PRO-28 | Group by vendor | PO-002 cancelled | Option 6 PO-002, then option 14 / OSGi: `procurement:cancel PO-002`; `procurement:reorder` | One PO per vendor; V-002 gets P-002 and P-003 together | Pass | Pass | `groupsByVendor` | - |
| TC-PRO-29 | Run twice | After TC-PRO-27 | Option 14 again / OSGi: `procurement:reorder` again | "No new purchase orders created"; both products skipped | Pass | Pass | `idempotent` | pro-29-spring.png, pro-29-osgi.png |
| TC-PRO-30 | Product without supplier | Low product on no price list | (unit test: P-006) | Skipped: "no vendor supplies it" | Pass | n/a | `skipsProductWithoutSupplier` | n/a |
| TC-PRO-31 | Nothing low | No low stock | (unit test) | No POs, nothing skipped | Pass | n/a | `nothingLow` | n/a |

### UC-PRO-06 Rate vendor performance by on-time delivery

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-PRO-32 | Vendor ratings (seed) | Seed data loaded | Option 15 / OSGi: `procurement:ratings` | V-001 100% A; V-002 50%, 2.0 days late, C; V-003 Not rated | Pass | Pass | `seedRatings` | pro-32-spring.png, pro-32-osgi.png |
| TC-PRO-33 | Rating after receipt | PO-005 due 2026-12-16 | Option 8 PO-005 (blank product), then option 15 / OSGi: `procurement:receive PO-005`; `procurement:ratings` | Received by 2026-12-16: V-003 1/1 on time, A. After that date the delivery is late: 0/1 on time, D | Pass | Pass | `ratingUpdatesAfterReceipt` | pro-33-spring.png, pro-33-osgi.png |
| TC-PRO-34 | Late delivery | "Today" 2026-12-20 | (unit test) | 1 overdue open PO; after receiving: 0 on time, 4.0 days late, D | Pass | n/a | `lateDelivery` | n/a |
| TC-PRO-35 | Grade boundaries | - | (unit test) | 90% A, 80% / 75% B, 50% C, 33% D, no history Not rated; unknown vendor error | Pass | n/a | `gradeBoundaries` | n/a |

### Gogo commands (OSGi only)

Unit tests in `procurement-osgi` (`ProcurementCommandsTest`): the real service with seed data, Inventory and Invoicing
mocked. They check argument handling and that the commands print the shared `ProcurementView` text.

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-PRO-36 | Command list | Procurement bundle Active | `procurement:usage`; `help` | Every command with an example; Gogo's own `help` still lists all commands | - | Pass | `everyFunctionIsACommand` | pro-36-osgi.png |
| TC-PRO-37 | UC1 commands | - | `create`, `edit`, `view`, `delete`, `cancel` | Same text as the Spring menu, e.g. "Created PO-007 (DRAFT)." | - | Pass | `uc1Commands` | - |
| TC-PRO-38 | Bad input | - | `procurement:create V-001 P-001`; `... P-001 ten`; rule violations | `ERROR: ...` lines, never a Java exception | - | Pass | `errorsArePrinted` | - |
| TC-PRO-39 | UC2 commands | - | `confirm`, `receive` with and without product | Stock sent to Inventory; PARTIALLY_RECEIVED then RECEIVED | - | Pass | `uc2Commands` | - |
| TC-PRO-40 | UC2 errors | - | receive on DRAFT, too many, confirm twice | `ERROR: ...`; Inventory not called | - | Pass | `uc2Errors` | - |
| TC-PRO-41 | UC3 command | PO-003 RECEIVED | `procurement:bill PO-003` twice | Bill created; second time "already billed: BILL-002" | - | Pass | `uc3Commands` | - |
| TC-PRO-42 | UC4 commands | - | `submit`, `approve` (self, manager), `reject`, `requisitions` | Same results as TC-PRO-20..25 | - | Pass | `uc4Commands` | - |
| TC-PRO-43 | UC4 errors | - | unknown product, qty 0, already decided, blank reason | `ERROR: ...` | - | Pass | `uc4Errors` | - |
| TC-PRO-44 | UC5 command | Low stock P-002, P-005 | `procurement:reorder` twice | PO for P-005; second run creates nothing | - | Pass | `uc5Commands` | - |
| TC-PRO-45 | UC6 command | - | `ratings`, `receive PO-005`, `ratings` | V-003 Not rated, then A - Excellent | - | Pass | `uc6Commands` | - |
| TC-PRO-46 | Dynamic services (OSGi) | All bundles Active | `procurement:create V-001 P-001 10`; `stop 6` (Inventory, check id with `lb`); `procurement:list`; `start 6`; `procurement:view PO-007` | After stop: "[procurement] missing InventoryService -> stopping", "Command not found: procurement:list"; after start: commands back, PO-007 still there | - | Pass | manual | pro-46-osgi.png |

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
| UAT-PRO-07 | A purchasing officer drafts an order, increases the quantity, then deletes it and cancels another order | Kristern Lim Yu Xi | OSGi | `procurement:create V-001 P-001 10 P-003 4`; `procurement:edit PO-007 P-001 20`; `procurement:delete PO-007`; `procurement:cancel PO-005` | Draft PO-007 for RM 352.00, then RM 652.00 after the edit; PO-007 deleted; PO-005 cancelled | PO-007 created at RM 352.00, RM 652.00 after the edit, then deleted; PO-005 cancelled | Pass | 2026-12-30 | |
| UAT-PRO-08 | The officer confirms an order; the warehouse receives 8 of 20 chairs, tries to receive too many, then receives the rest | Kristern Lim Yu Xi | OSGi | `procurement:confirm PO-002`; `procurement:receive PO-005 P-004 8`; `procurement:receive PO-005 P-004 50`; `procurement:receive PO-005`; `inventory:products` | PO-002 confirmed; PO-005 PARTIALLY_RECEIVED; 50 refused (only 12 still expected); PO-005 RECEIVED; Office Chair on hand 25 -> 45 | PO-002 confirmed; PO-005 PARTIALLY_RECEIVED after 8 chairs; 50 refused (only 12 still expected); PO-005 RECEIVED; Office Chair on hand 45 | Pass | 2026-12-30 | |
| UAT-PRO-09 | Accounts tries to bill an order that has not arrived, bills a received order, then bills it again by mistake | Kristern Lim Yu Xi | OSGi | `procurement:bill PO-005`; `procurement:bill PO-003`; `procurement:bill PO-003`; `invoicing:list` | PO-005 refused; BILL-002 created for RM 3,000.00; second attempt refused (already billed); BILL-002 listed once in Invoicing | PO-005 refused (CONFIRMED, goods not received); BILL-002 created for RM 3,000.00; second attempt refused (already billed); BILL-002 listed once in Invoicing | Pass | 2026-12-30 | |
| UAT-PRO-10 | A clerk requests screws and cannot approve the request; the manager approves it and rejects another | Kristern Lim Yu Xi | OSGi | `procurement:submit P-003 50 "Aiman (Warehouse)" "Screws for new racks"`; `procurement:approve PR-004 "Aiman (Warehouse)"`; `procurement:approve PR-004 "Farid (Manager)"`; `procurement:reject PR-001 "Farid (Manager)" "No budget this month"`; `procurement:requisitions` | Self-approval refused; manager's approval creates draft PO-007 from Besi Kuat (cheapest), RM 625.00; PR-001 REJECTED with the reason | Self-approval refused; the manager's approval created draft PO-007 from Besi Kuat, RM 625.00; PR-001 REJECTED with the reason | Pass | 2026-12-30 | |
| UAT-PRO-11 | The manager re-orders everything that is low on stock, twice by mistake | Kristern Lim Yu Xi | OSGi | `procurement:reorder`; `procurement:reorder` | First: PO-007 for 17 dining tables, RM 18,700.00; second: no new purchase orders | First: PO-007 for 17 dining tables, RM 18,700.00; second: no new purchase orders | Pass | 2026-12-30 | |
| UAT-PRO-12 | The manager compares suppliers before and after a delivery that arrives late | Kristern Lim Yu Xi | OSGi | `procurement:ratings`; `procurement:receive PO-005`; `procurement:ratings` | Timber Supply A, Besi Kuat C, Perabot Nusantara Not rated with 1 overdue order; after the late delivery Perabot Nusantara is 0% on time, D - Poor | Timber Supply A, Besi Kuat C, Perabot Nusantara Not rated with 1 overdue order; after the late delivery Perabot Nusantara is 0% on time, 14 days late, D - Poor | Pass | 2026-12-30 | |
| UAT-PRO-13 | Inventory is switched off for maintenance, then switched on again, with no data lost | Kristern Lim Yu Xi | OSGi | `procurement:create V-001 P-001 10`; `lb`; `stop <inventory id>`; `procurement:list`; `start <inventory id>`; `procurement:view PO-007` | "Command not found" while Inventory is off; afterwards PO-007 is still there, RM 300.00 | "Command not found" while Inventory was off; after starting it again PO-007 was still there, RM 300.00 | Pass | 2026-12-30 | |
