package com.ospringerp.procurement.api;

import java.util.List;
import java.util.Optional;

/**
 * Procurement Management - public service contract.
 * <p>
 * <b>FROZEN API</b> (see docs/api-contracts.md): methods marked "Contract" are used by other modules
 * and must not change without their agreement. The owner may ADD new methods freely.
 * <p>
 * <b>PLACEHOLDER - owner replaces.</b> Owner: Alysha Hannani. This skeleton has ONE use case so the module builds and runs in both
 * runtimes. Planned use cases (TODO):
 * <ul>
 *   <li>Manage purchase orders (CRUD)</li>
 *   <li>Confirm purchase order and receive goods (InventoryService.receiveStock)</li>
 *   <li>Create vendor bill from purchase order (InvoicingService.createVendorBill / findInvoiceBySource)</li>
 *   <li>Submit and approve purchase requisition</li>
 *   <li>Generate draft purchase orders for low-stock items (InventoryService.lowStockProducts)</li>
 *   <li>Rate vendor performance by on-time delivery</li>
 * </ul>
 * Uses: Inventory, Invoicing (API only, already injected into ProcurementServiceImpl).
 */
public interface ProcurementService {

    /** UC: list all purchase orders (PLACEHOLDER - owner replaces). */
    List<PurchaseOrder> listPurchaseOrders();

    /** Lists all vendors, ordered by id. */
    List<Vendor> listVendors();

    /**
     * Contract (Invoicing, and any module holding a vendor id): finds one vendor; empty if the id is unknown.
     */
    Optional<Vendor> findVendor(String vendorId);
}
