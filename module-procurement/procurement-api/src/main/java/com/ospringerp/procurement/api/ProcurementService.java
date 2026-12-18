package com.ospringerp.procurement.api;

import com.ospringerp.invoicing.api.Invoice;
import java.util.List;
import java.util.Optional;

/**
 * Procurement Management - public service contract.
 * <p>
 * <b>FROZEN API</b> (see docs/api-contracts.md): methods marked "Contract" are used by other modules
 * and must not change without their agreement. The owner may ADD new methods freely.
 * <p>
 * Owner: Alysha Hannani. Use cases (descriptions: docs/uml/procurement-use-cases.md,
 * test cases: docs/testing/procurement-test-cases.md):
 * <ul>
 *   <li>UC-PRO-01 Manage purchase orders (list, view, create, edit, delete, cancel)</li>
 *   <li>UC-PRO-02 Confirm purchase order and receive goods (InventoryService.receiveStock)</li>
 *   <li>UC-PRO-03 Create vendor bill from purchase order (InvoicingService.createVendorBill / findInvoiceBySource)</li>
 *   <li>UC-PRO-04 Submit and approve purchase requisition</li>
 *   <li>UC-PRO-05 Generate draft purchase orders for low-stock items (InventoryService.lowStockProducts)</li>
 *   <li>UC-PRO-06 Rate vendor performance by on-time delivery</li>
 * </ul>
 * Uses: Inventory, Invoicing (API only, injected into ProcurementServiceImpl).
 */
public interface ProcurementService {

    // ---------- UC1 Manage purchase orders ----------

    /** Lists all purchase orders, ordered by id. */
    List<PurchaseOrder> listPurchaseOrders();

    /** One purchase order; empty if the id is unknown. */
    Optional<PurchaseOrder> findPurchaseOrder(String purchaseOrderId);

    /**
     * Creates a DRAFT purchase order dated today. Unit prices come from the vendor's supplier price list,
     * and the expected date is today plus the longest lead time of its lines.
     *
     * @throws IllegalArgumentException unknown vendor or product, no items, the same product twice,
     *                                  or a product the vendor does not supply
     */
    PurchaseOrder createPurchaseOrder(String vendorId, List<PurchaseOrderItem> items);

    /**
     * Edits a DRAFT purchase order: sets the quantity of a product (adds the line if it is new, removes it if
     * {@code qty} is 0). Prices and expected date are recalculated.
     *
     * @throws IllegalArgumentException unknown PO or product, negative qty, product not supplied by the vendor,
     *                                  or removing the last line
     * @throws IllegalStateException    the PO is not DRAFT
     */
    PurchaseOrder setLineQuantity(String purchaseOrderId, String productId, int qty);

    /**
     * Deletes a DRAFT purchase order that was not created from a requisition.
     *
     * @throws IllegalArgumentException unknown PO
     * @throws IllegalStateException    not DRAFT, or created from a requisition (cancel it instead)
     */
    void deletePurchaseOrder(String purchaseOrderId);

    /**
     * Cancels a DRAFT or CONFIRMED purchase order before any goods were received.
     *
     * @throws IllegalArgumentException unknown PO
     * @throws IllegalStateException    any other status
     */
    PurchaseOrder cancelPurchaseOrder(String purchaseOrderId);

    // ---------- UC2 Confirm purchase order and receive goods ----------

    /**
     * Confirms a DRAFT purchase order: it is now sent to the vendor and can no longer be edited. The expected
     * date is recalculated as today plus the longest lead time, because the vendor's promise starts now.
     *
     * @throws IllegalArgumentException unknown PO
     * @throws IllegalStateException    the PO is not DRAFT
     */
    PurchaseOrder confirmPurchaseOrder(String purchaseOrderId);

    /**
     * Receives {@code qty} of one product on a CONFIRMED or PARTIALLY_RECEIVED purchase order and adds it to
     * stock ({@code InventoryService.receiveStock(productId, qty, purchaseOrderId)}). The PO becomes
     * PARTIALLY_RECEIVED, or RECEIVED (with today as received date) once every line is complete.
     *
     * @throws IllegalArgumentException unknown PO, product not on the PO, qty &lt;= 0 or more than still expected
     * @throws IllegalStateException    the PO is not CONFIRMED or PARTIALLY_RECEIVED
     */
    PurchaseOrder receiveGoods(String purchaseOrderId, String productId, int qty);

    /**
     * Receives everything still expected on every line (see {@link #receiveGoods}); the PO becomes RECEIVED.
     *
     * @throws IllegalArgumentException unknown PO
     * @throws IllegalStateException    the PO is not CONFIRMED or PARTIALLY_RECEIVED
     */
    PurchaseOrder receiveAllGoods(String purchaseOrderId);

    // ---------- UC3 Create vendor bill from purchase order ----------

    /**
     * Creates the vendor bill for a fully RECEIVED purchase order in Invoicing
     * ({@code InvoicingService.createVendorBill}, amount = PO total) and marks the PO BILLED.
     * A purchase order is billed at most once.
     *
     * @return the new vendor bill ("BILL-...", DRAFT)
     * @throws IllegalArgumentException unknown PO
     * @throws IllegalStateException    the PO is not RECEIVED, or Invoicing already has a bill for it
     */
    Invoice createVendorBill(String purchaseOrderId);

    /** The vendor bill created from this purchase order, if any (looked up in Invoicing). */
    Optional<Invoice> findVendorBill(String purchaseOrderId);

    // ---------- UC4 Submit and approve purchase requisition ----------

    /** Lists all requisitions, ordered by id. */
    List<PurchaseRequisition> listRequisitions();

    /** One requisition; empty if the id is unknown. */
    Optional<PurchaseRequisition> findRequisition(String requisitionId);

    /**
     * Submits a request to buy a product (status SUBMITTED, dated today).
     *
     * @throws IllegalArgumentException unknown product, qty &lt;= 0, or blank requester / reason
     */
    PurchaseRequisition submitRequisition(String productId, int qty, String requestedBy, String reason);

    /**
     * Approves a SUBMITTED requisition and creates a DRAFT purchase order for it from the cheapest vendor on the
     * supplier price list (tie: shorter lead time). The PO keeps the requisition id.
     *
     * @throws IllegalArgumentException unknown requisition, blank approver, or approver is the requester
     * @throws IllegalStateException    not SUBMITTED, or no vendor supplies the product
     */
    PurchaseRequisition approveRequisition(String requisitionId, String approvedBy);

    /**
     * Rejects a SUBMITTED requisition with a reason. No purchase order is created.
     *
     * @throws IllegalArgumentException unknown requisition, blank approver or reason, or approver is the requester
     * @throws IllegalStateException    not SUBMITTED
     */
    PurchaseRequisition rejectRequisition(String requisitionId, String rejectedBy, String reason);

    // ---------- UC5 Generate draft purchase orders for low-stock items ----------

    /**
     * Asks Inventory for low-stock products ({@code InventoryService.lowStockProducts}: available &lt; min) and
     * creates DRAFT purchase orders to bring each back to its max level (qty = max - available). Each product is
     * bought from its cheapest vendor (tie: shorter lead time); products of the same vendor share one PO.
     * <p>
     * Skipped, with the reason: products already on an open PO (DRAFT, CONFIRMED or PARTIALLY_RECEIVED), so running
     * this twice never orders twice; products no vendor supplies; products whose max level is not above available.
     */
    LowStockReorderResult generateLowStockPurchaseOrders();

    // ---------- UC6 Rate vendor performance by on-time delivery ----------

    /** Ratings of all vendors, ordered by vendor id (see {@link VendorRating} for the rules). */
    List<VendorRating> rateVendors();

    /**
     * Rating of one vendor.
     *
     * @throws IllegalArgumentException unknown vendor
     */
    VendorRating rateVendor(String vendorId);

    // ---------- Vendors and supplier price list ----------

    /** Supplier price list: which vendor sells which product, price and lead time. Ordered by vendor, product. */
    List<SupplierPrice> listSupplierPrices();

    /** Lists all vendors, ordered by id. */
    List<Vendor> listVendors();

    /**
     * Contract (Invoicing, and any module holding a vendor id): finds one vendor; empty if the id is unknown.
     */
    Optional<Vendor> findVendor(String vendorId);
}
