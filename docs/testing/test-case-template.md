# Test cases

One table per module. Every use case needs at least one positive and one negative case.
Run each case in **both** runtimes and record both results. Test-case IDs match the JUnit
`@DisplayName` where a unit test exists (e.g. `TC-INV-03`).

## Module: Inventory & Warehouse Management (example rows)

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| TC-INV-01 | List products | Seed data loaded | Spring: Inventory > 1 / OSGi: `inventory:products` | 5 products P-001..P-005 | Pass | Pass | `InventoryServiceImplTest.listProducts` | inv-01-spring.png, inv-01-osgi.png |
| TC-INV-03 | Reserve stock | P-001 available 110 | Reserve P-001, qty 5 / `inventory:reserve P-001 5` | "Available now: 105" | | | `reserveStock` | |
| TC-INV-04 | Reserve stock (insufficient) | P-005 available 3 | Reserve P-005, qty 4 | Error "Insufficient stock", stock unchanged | | | `reserveInsufficient` | |
| TC-INV-05 | Reserve stock (invalid qty) | - | Reserve P-001, qty 0 | Error "Quantity must be greater than 0" | | | `reserveRejectsNonPositive` | |

## Module: <name>

| TC ID | Use case | Pre-condition | Steps / input | Expected result | Spring result | OSGi result | Unit test | Screenshot |
|---|---|---|---|---|---|---|---|---|
| | | | | | | | | |

---

# User acceptance testing (UAT)

Performed by a team member who is **not** the module owner, acting as the end user.

| UAT ID | Scenario (business language) | Tester | Runtime | Steps | Expected | Actual | Pass/Fail | Date | Comments |
|---|---|---|---|---|---|---|---|---|---|
| UAT-01 | A salesperson checks whether 4 dining tables can be delivered | | Spring | Sales > 2, P-005, 4 | "CANNOT fulfil (short by 1)" | | | | |
| UAT-02 | Same check after the Inventory bundle is stopped | | OSGi | `stop <inventory id>`, `sales:check P-005 4` | Command not found (Sales unavailable) | | | | |
| | | | | | | | | | |
