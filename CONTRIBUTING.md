# Contributing to OSpringERP

This guide tells each module owner how to work **independently** in their own folder
without breaking anyone else. Read the [5 rules in the README](README.md#the-5-rules) first.

## 1. One-time setup

1. Install **JDK 17+** and **Git**. Check: `java -version`, `git --version`.
2. Clone the repository and build it once:
   ```powershell
   git clone <repo-url>
   cd OSpringERP
   .\mvnw.cmd clean install
   ```
3. Open the folder in IntelliJ IDEA / VS Code as a **Maven project** (open the root `pom.xml`).
4. Run both runtimes once (see README) so you know what "working" looks like.

## 2. Who may edit what

Stay inside your own boundary and you will never block or break a teammate.

### Ownership

| Member | Owns (full edit rights) |
|---|---|
| Abdul Rauf Hazim | `module-sales/**` |
| Alysha Hannani | `module-procurement/**` |
| Goh Haw Yee | `module-inventory/**` |
| Kristern Lim Yu Xi | `module-invoicing/**` |
| Md. Raiyan Takrim | `module-accounting/**` |

Each member also owns **their own files** in `docs/`. Copy the templates, never edit them, so nobody's
edits conflict:

- `docs/testing/<module>-test-cases.md` (copy of `test-case-template.md`)
- `docs/uml/<module>-use-cases.md` (copy of `use-case-description-template.md`)
- `docs/report/screenshots/<module>-*.png`

### Inside your own module: free to change

- **`-core`:** all business logic, repositories, seed data, views and tests. Replace every
  `PLACEHOLDER - owner replaces` section.
- **`-api`:** **add** new methods, records, enums and exceptions for your own use cases.
- **`-spring`:** add beans and menu options in `XConfig` / `XMenu`.
- **`-osgi`:** add Gogo commands in `XCommands`, and their names in `XActivator`.
- **Your module's `pom.xml` files:** add a dependency on another module's **`-api`** only, or a test library.

### Inside your own module: do NOT change (other modules depend on it)

| Do not change | Why | Examples |
|---|---|---|
| Signature or behaviour of methods marked **"Contract"** | Other modules call them | `createDeliveryOrder`, `createCustomerInvoice`, `postJournalEntry`, `findCustomer` |
| Fields of records other modules use (adding a field counts too) | It breaks their code | `Product`, `DeliveryOrder`, `DeliveryLine`, `Customer`, `Vendor`, `Invoice`, `JournalLine`, `JournalEntry`, `StandardAccounts` |
| Seed-data ids other modules refer to (adding new ones is fine) | `SeedDataConsistencyTest` fails | `P-001`..`P-005`, `C-001`..`C-003`, `SO-001`..`SO-004`, `V-001`, `V-002`, `PO-001`, `PO-002`, account codes 1000/1100/2000/4000/5000 |
| Your menu's `title()` and `order()` | The Spring test checks all 5 titles and their order | `"Inventory & Warehouse Management"`, order 3 |
| Names that identify the module | Both runtimes and the build depend on them | folder names, artifactIds (`sales-core`...), packages `com.ospringerp.<module>`, `Bundle-SymbolicName`, Gogo scope (`sales:`) |
| The project rules | The build or CI fails | Spring/OSGi imports in `-core`; bean names without your module prefix; depending on another module's `-core` |

The full contract list is in [docs/api-contracts.md](docs/api-contracts.md).

### Shared files: technical lead only

| Path | What it is |
|---|---|
| `pom.xml` (root) | Versions, module list, shared plugins |
| `mvnw`, `mvnw.cmd`, `.mvn/` | Maven Wrapper |
| `.github/` | CI workflow, PR template |
| `.gitignore`, `.gitattributes` | Repository settings |
| `erp-common/` | Shared Money, ConsoleTable, menu contracts |
| `erp-osgi-support/` | `RequiredServices` helper |
| `erp-spring-app/` | Spring runtime, main menu and the shared tests |
| `erp-osgi-runtime/` | Felix launcher and bundle list |
| `README.md`, `CONTRIBUTING.md`, `docs/api-contracts.md` | Shared documentation |
| `docs/testing/test-case-template.md`, `docs/uml/use-case-description-template.md` | Templates: copy, don't edit |
| **Another member's `module-*` folder** | Never, not even to "fix" something: ask the owner |

Think you need to change one of these, e.g. a new helper in `erp-common`, a third-party library
(such as PDF/Excel export for Accounting) or a contract change? Open a pull request and ask the
technical lead to review it.

## 3. The cross-module APIs are already decided and frozen

Your `<x>-api` is the only thing other modules can see. Everything one module needs from another is
already **declared, implemented and wired**. Read **[docs/api-contracts.md](docs/api-contracts.md)**:
it lists every method, who calls it, and exactly how it behaves.

- **You call another module:** the service is already a constructor parameter of your `XServiceImpl`,
  in both runtimes. Just use it, and mock it with Mockito in your tests.
- **Another module calls you:** a working reference implementation is already there and
  `CrossModuleContractTest` checks it. You may improve the code behind the method, but keep the
  signature and the documented behaviour.
- **Anything else in your module is up to you.** Add methods, records, repositories and menus freely.
  Only the contract methods (marked "Contract" in Javadoc) are frozen.
- Put only interfaces, records, enums and exceptions in `-api`. No logic, no storage.

| Module | Uses (through `-api` only) | Contract methods it calls |
|---|---|---|
| Sales | Inventory, Invoicing | `createDeliveryOrder`, `releaseReservation`, `receiveStock` (returns); `createCustomerInvoice`, `findInvoiceBySource`, `outstandingAmount` |
| Procurement | Inventory, Invoicing | `lowStockProducts`, `receiveStock`; `createVendorBill`, `findInvoiceBySource` |
| Invoicing | Accounting | `postJournalEntry` with `StandardAccounts` codes |
| Inventory | none | |
| Accounting | none | |

No cycles are allowed (e.g. Accounting must never call Invoicing back). Maven will refuse to build a cycle.

### Decided: who owns shared concepts

Concepts used by several modules have exactly ONE owner. The record lives only in the owner's `-api`.

| Concept | Owner (record) | Ids | Used by (by id) | Lookup |
|---|---|---|---|---|
| Product | Inventory (`inventory-api` `Product`) | `P-001`... | Sales, Procurement | `InventoryService.findProduct` |
| Customer | Sales (`sales-api` `Customer`) | `C-001`... | Invoicing | `SalesService.findCustomer` |
| Vendor | Procurement (`procurement-api` `Vendor`) | `V-001`... | Invoicing | `ProcurementService.findVendor` |

Rules:
1. **Never create your own copy** of another module's concept (no `Customer` class in Invoicing).
   Store its **id** and, if you need to display it, a copy of the name. Example: `Invoice(partnerId, partnerName, ...)`.
2. **Copy at the moment of the business event**: an invoice keeps the customer name it was issued with,
   even if the customer is renamed later. Real ERPs do this too.
3. **No call-backs, no cycles**: the caller passes the data the provider needs. Sales calls
   `createCustomerInvoice(..., customerId, customerName, ...)`, so Invoicing never calls Sales.
   If Invoicing called `SalesService` while Sales calls `InvoicingService`, Spring would fail with a circular
   dependency, and in OSGi neither bundle would ever start (each would wait for the other).
4. **Seed data uses the owner's ids**: `SO-001` refers to `C-001` and `P-005`, `PO-001` to `V-001`,
   `INV-001` to `C-003`. `SeedDataConsistencyTest` fails the build if an id or name gets out of sync.

### Planned use cases (from the proposal)

| Module | Use cases |
|---|---|
| Sales (Abdul Rauf Hazim) | Manage quotations and sales orders; Confirm sales order and generate delivery order; Invoice sales order; Check customer credit limit on confirmation; Approve discounts above threshold; Process sales return with stock reversal |
| Procurement (Alysha Hannani) | Manage purchase orders; Confirm purchase order and receive goods; Create vendor bill from purchase order; Submit and approve purchase requisition; Generate draft purchase orders for low-stock items; Rate vendor performance by on-time delivery |
| Inventory (Goh Haw Yee) | Manage products, categories and units of measure; Check availability and reserve stock for deliveries; Process deliveries with back orders; Send low-stock alerts using min/max levels; Adjust stock after stock-take with reason log; View stock movement history per product |
| Invoicing (Kristern Lim Yu Xi) | Manage customer invoices and vendor bills; Validate invoice from draft to open; Register full or partial payments; Calculate due dates from payment terms; Send overdue invoice reminders; Generate AR/AP aging report |
| Accounting (Md. Raiyan Takrim) | Manage chart of accounts, journals and taxes; Post journal entries automatically from invoices and payments; Monitor KPI dashboard; Generate profit & loss and balance sheet statements; Close and lock accounting periods; Export financial reports to PDF/Excel |

Placeholder modules contain `PLACEHOLDER - owner replaces`: search for it and replace it with your real code.

## 4. How to add a use case (6 steps)

Use **Inventory** (`module-inventory`) as the worked template, and **Sales** when you need another module.
The example below adds "adjust stock" to Inventory.

### Step 1: API (`<x>-api`)
Add the method (and any new record/exception) to your service interface. Document it with Javadoc,
including the exceptions it throws.
```java
// InventoryService.java
Product adjustStock(String productId, int newQtyOnHand, String reason);
```

### Step 2: Core + unit test (`<x>-core`)
- Implement it in `service/XServiceImpl`. Plain Java only, with validation rules in here.
- Need storage? Add methods to `repository/XRepository` and `InMemoryXRepository`.
- Need seed data? Add it to `seed/XSeedData`.
- Add console output to `view/XView` (return a `String`; use `ConsoleTable` and `Money`).
- Write JUnit 5 tests in `src/test/java`, with one positive case and the important negative cases.
  Name them `@DisplayName("TC-<MOD>-<nn> ...")` so they map to `docs/testing`.
- Need another module? Add its **`-api`** dependency to your `-core` `pom.xml`, take the interface in
  your constructor, and **mock it with Mockito** in tests (see `SalesServiceImplTest`).

### Step 3: Spring (`<x>-spring`)
- New constructor dependency? Add it as a parameter of the `@Bean` method in `XConfig`.
  Spring injects other modules' services by type.
- **Every bean name must start with your module name**, e.g. `@Bean public CustomerRepository salesCustomerRepository()`,
  not `customerRepository()`. All modules share one Spring context, and Spring Boot refuses to start
  when two modules define the same bean name. `BeanNamingConventionTest` fails the build if you forget.
- Add a menu option in `XMenu.open(...)` that reads input with `ConsoleInput` and prints `XView` output.

### Step 4: OSGi (`<x>-osgi`)
- Add a public method to `XCommands` that prints the **same** `XView` output.
- Add the method name to `osgi.command.function` in `XActivator`
  (e.g. `{"products", "lowstock", "reserve", "adjust"}`). That gives you `inventory:adjust P-001 50 "stock-take"`.
- Depending on other modules' services? **Already done** for Sales, Procurement and Invoicing: their
  activators use `RequiredServices` from `erp-osgi-support`. It starts your module only when **all** the
  services it needs are available, and stops it when **any** of them disappears. You only need this if you
  add a *new* dependency (which also means a new contract in `docs/api-contracts.md`).
  Never write the `ServiceTracker` logic yourself. The pattern, for reference:
     ```java
     // BundleActivator.start(context)
     required = new RequiredServices(context, "procurement", this,
             InventoryService.class, InvoicingService.class);
     required.open();

     // Lifecycle.start(services): all present -> build objects, register service + commands
     var service = new ProcurementServiceImpl(repository,
             services.get(InventoryService.class), services.get(InvoicingService.class));

     // Lifecycle.stop(): one went away -> unregister what start() registered
     // BundleActivator.stop(context): required.close();
     ```

### Step 5: Test in both runtimes and take screenshots
```powershell
.\mvnw.cmd clean install
java -jar erp-spring-app/target/erp-spring-app.jar
java -jar erp-osgi-runtime/target/erp-osgi-runtime.jar
```
Run the same input in both and check the output is identical. Save screenshots in
`docs/report/screenshots/` as `<mod>-<tc>-spring.png` / `<mod>-<tc>-osgi.png`.

### Step 6: Record the test cases
Fill in `docs/testing/test-case-template.md` (copy it to `docs/testing/<module>-test-cases.md`) with
**both** the Spring and the OSGi result, and describe the use case using
`docs/uml/use-case-description-template.md`.

## 5. Testing responsibilities

**Each member is in charge of testing their own module.** The tests already in the repository only cover
the skeleton. None of the planned use cases are tested yet, because none are built yet.

### What already exists (and who owns it)

| Tests | Where | Owner | What they are |
|---|---|---|---|
| Starter tests per module | `module-<x>/<x>-core/src/test/` | **Module owner** | Examples for the skeleton code only (e.g. Inventory TC-INV-01..12, Sales TC-SAL-01..06). Yours to keep, change or replace. |
| System guard tests | `erp-spring-app/src/test/` | Technical lead | `CrossModuleContractTest`, `SeedDataConsistencyTest`, `BeanNamingConventionTest`, `ErpSpringApplicationTest`. They protect the whole system. **Do not edit**: if one fails, fix your code. |
| Shared library tests | `erp-common`, `erp-osgi-support` | Technical lead | Money, ConsoleTable, RequiredServices |

### What every member must deliver, for each of their use cases (at least 4)

1. **Unit tests** in `module-<x>/<x>-core/src/test/java/...`
   - JUnit 5, with other modules **mocked** with Mockito (see `SalesServiceImplTest`, `InvoicingServiceImplTest`).
   - At least **one positive and one negative** case per use case (valid input, plus each important error).
   - Name each test `@DisplayName("TC-<MOD>-<nn> ...")` and continue your module's numbering
     (Sales from TC-SAL-07, Procurement from TC-PRO-03, Inventory from TC-INV-13, Invoicing from TC-IVC-06,
     Accounting from TC-ACC-05).
   - Run only your module's tests while working:
     ```powershell
     .\mvnw.cmd -pl module-sales/sales-core -am test
     ```
2. **Manual test in both runtimes**: run the use case in the Spring menu **and** with its Gogo command,
   check the output is identical, and take screenshots: `docs/report/screenshots/<mod>-<tc>-spring.png` and
   `<mod>-<tc>-osgi.png`.
3. **Test-case table** in `docs/testing/<module>-test-cases.md` (copy of the template), with a row per
   test case and **both** a Spring result and an OSGi result.
4. **UAT** (user acceptance testing): each owner organises UAT for their module. As the template says, it is
   carried out by a teammate who is **not** the module owner, acting as the end user, so book a teammate early.
   The owner records the results in the UAT table of their test-case file.

### Extra duty for contract providers (Inventory, Invoicing, Accounting, Sales, Procurement)

If other modules call your methods (see [docs/api-contracts.md](docs/api-contracts.md)), your unit tests must
also cover the behaviour the contract promises: return values, error cases, ids. When you rewrite a
contract method, keep `CrossModuleContractTest` green.

### Before every pull request

- `.\mvnw.cmd clean install` passes on your machine (all modules, all tests). CI runs the same on GitHub.
- New use cases have their unit tests, screenshots and test-case rows in the same PR.

## 6. Git workflow

1. Update `main`: `git checkout main` then `git pull`.
2. Create your branch: `git checkout -b feature/<module>-<short-description>`
   (e.g. `feature/inventory-adjust-stock`).
3. Commit small, working steps. Message format: `<module>: <what changed>`
   (e.g. `inventory: add adjust stock use case with tests`).
4. Before pushing: `.\mvnw.cmd clean install` must pass.
5. Push your branch and open a **pull request** into `main`. Fill in the PR template checklist.
6. CI must be green and one teammate must review before merging. **Never push directly to `main`.**
7. After merging, everyone runs `git pull` on `main` and rebuilds.

## 7. Naming conventions

| Thing | Convention | Example |
|---|---|---|
| Maven artifactId | `<module>-<layer>` | `inventory-core` |
| Java package | `com.ospringerp.<module>.<api\|core\|spring\|osgi>` | `com.ospringerp.inventory.api` |
| Service interface / impl | `XService` / `XServiceImpl` | `InventoryService`, `InventoryServiceImpl` |
| Repository | `XRepository` + `InMemoryXRepository` | `ProductRepository` |
| Seed data / view | `XSeedData` / `XView` | `InventorySeedData`, `InventoryView` |
| Spring wiring / menu | `XConfig` / `XMenu` | `InventoryConfig`, `InventoryMenu` |
| Spring bean names (`@Bean` methods, `@Component` classes) | start with the module name | `inventoryProductRepository`, `salesService`, `salesMenu` |
| OSGi activator / commands | `XActivator` / `XCommands` | `InventoryActivator`, `InventoryCommands` |
| Gogo command | `<module>:<verb>` (lower case) | `inventory:lowstock`, `sales:check P-005 4` |
| Bundle-SymbolicName | `com.ospringerp.<module>.<api\|osgi>` | `com.ospringerp.inventory.osgi` |
| Entity ids | `<PREFIX>-<nnn>` (use `IdGenerator`) | `P-001`, `SO-004`, `PO-002`, `INV-003` |
| Use case / test ids | `UC-<MOD>-<nn>` / `TC-<MOD>-<nn>` (SAL, PRO, INV, IVC, ACC) | `TC-INV-04` |
| Branch | `feature/<module>-<desc>`, `fix/<module>-<desc>` | `feature/sales-credit-limit` |
| Money | always `Money` (RM, 2 decimals), never `double` | `Money.of("19.90")` |

## 8. Troubleshooting

| Problem | Fix |
|---|---|
| `mvnw` "permission denied" (macOS/Linux) | `chmod +x mvnw` or run `sh ./mvnw ...` |
| OSGi bundle stays **Installed**, not Active | `start <id>` shows the reason, often `Unresolved requirement: Import-Package ...`. You are using a package that no bundle exports. Use only `-api` packages and `com.ospringerp.common.*`. |
| `Command not found: <x>:<verb>` | Method missing from `osgi.command.function` in your activator, the method is not `public`, or the service it depends on is not available (check `lb`). |
| `BeanNamingConventionTest` fails: "should start with '<module>'" | Rename the `@Bean` method (or `@Component` class) so it begins with your module name. |
| `CrossModuleContractTest` fails | A contract method no longer behaves as `docs/api-contracts.md` says. If you are the provider, fix your implementation, not the test. |
| OSGi: your commands vanish when another bundle stops | Expected: your module is offline while a service it needs is missing (see the dependency map in `docs/api-contracts.md`). Start that bundle again. |
| Spring: `No qualifying bean of type ...` | Add the `@Bean` method in your `XConfig`, and make sure the providing module's `-spring` jar is a dependency of `erp-spring-app`. |
| Spring and OSGi output differ | Both must print the string returned by `XView`. Never format output in the menu or the command. |

### Why `BundleActivator` + `ServiceTracker` (and not Declarative Services)?
They make the OSGi mechanics visible: registering services, tracking them, and reacting when they
disappear. `RequiredServices` is our own ~190-line wrapper around plain `ServiceTracker`s, so the
mechanism is still in the codebase to read and explain. That is exactly what the report compares with Spring's dependency injection.
Declarative Services (`@Component`/`@Reference` with Felix SCR) would hide this mechanism.
It can be discussed in the report as the "modern OSGi" alternative.
