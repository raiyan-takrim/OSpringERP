## What does this PR do?
<!-- One or two sentences. Link the use case, e.g. "UC-INV-03 Reserve stock". -->

## Module
- [ ] Sales  - [ ] Procurement  - [ ] Inventory  - [ ] Invoicing  - [ ] Accounting  - [ ] Shared (needs group lead review)

## Checklist
- [ ] I only changed files I own (see CONTRIBUTING.md section 2 "Who may edit what"), or this PR is an agreed shared change
- [ ] I did not change contract methods, records other modules use, shared seed ids, or my menu title/order
- [ ] `-core` has no `org.springframework` / `org.osgi` imports
- [ ] I use other modules only through their `-api`
- [ ] I did **not** change another module's `-api` (or the owner approved it in this PR)
- [ ] Unit tests added/updated in `-core`, `mvnw clean install` passes locally
- [ ] Tested in **Spring** (`java -jar erp-spring-app/target/erp-spring-app.jar`)
- [ ] Tested in **OSGi** (`java -jar erp-osgi-runtime/target/erp-osgi-runtime.jar`) and output matches Spring
- [ ] Test cases recorded in `docs/testing/` and screenshots in `docs/report/screenshots/`

## Screenshots / console output
<!-- Paste the Spring menu output and the matching Gogo command output. -->
