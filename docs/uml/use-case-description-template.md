# Use case description template

Copy this block once per use case into your module's section of the report.
Use-case IDs: `UC-<MOD>-<nn>` with MOD = SAL, PRO, INV, IVC, ACC.

| Field | Description |
|---|---|
| **Use case ID** | UC-INV-03 |
| **Use case name** | Reserve stock for a delivery |
| **Module / Owner** | Inventory & Warehouse Management / Goh Haw Yee |
| **Primary actor** | Warehouse Clerk |
| **Secondary actors** | Sales module (via `InventoryService`) |
| **Description** | Reserves available stock so it cannot be promised twice. |
| **Pre-conditions** | Product exists; user is in the Inventory menu / Gogo shell. |
| **Post-conditions (success)** | `qtyReserved` increased by the quantity; available decreased. |
| **Post-conditions (failure)** | Stock unchanged; error message shown. |
| **Trigger** | Clerk chooses "Reserve stock" (Spring) or runs `inventory:reserve <id> <qty>` (OSGi). |

**Main flow**

1. Actor enters product id and quantity.
2. System checks quantity > 0.
3. System finds the product.
4. System checks available >= quantity.
5. System increases reserved quantity and shows the new available quantity.

**Alternative / exception flows**

- 2a. Quantity <= 0: system shows "Quantity must be greater than 0".
- 3a. Unknown product: system shows "Unknown product: <id>".
- 4a. Not enough stock: system shows "Insufficient stock ... requested X, available Y".

**Business rules:** available = on hand - reserved.
**Includes / extends:** (e.g. <<include>> Check availability)
**Spring entry point:** `InventoryMenu` option 3 &nbsp;|&nbsp; **OSGi entry point:** `inventory:reserve`
