package com.ospringerp.procurement.core.seed;

import com.ospringerp.common.Money;
import com.ospringerp.procurement.api.PurchaseOrder;
import com.ospringerp.procurement.api.PurchaseOrderLine;
import com.ospringerp.procurement.api.PurchaseOrderStatus;
import com.ospringerp.procurement.api.PurchaseRequisition;
import com.ospringerp.procurement.api.RequisitionStatus;
import com.ospringerp.procurement.api.SupplierPrice;
import com.ospringerp.procurement.api.Vendor;
import com.ospringerp.procurement.core.repository.PurchaseOrderRepository;
import com.ospringerp.procurement.core.repository.RequisitionRepository;
import com.ospringerp.procurement.core.repository.SupplierPriceRepository;
import com.ospringerp.procurement.core.repository.VendorRepository;
import java.time.LocalDate;
import java.util.List;

/**
 * Demo data (fictional). Ids used by other modules must not change:
 * V-001/V-002 (InvoicingSeedData), PO-001 (BILL-001, RM 4,800), PO-002 (CrossModuleContractTest).
 * Product ids and names match InventorySeedData.
 * <p>
 * Designed for the demos: PO-002 (DRAFT) and PO-005 (CONFIRMED) can be confirmed/received,
 * PO-003, PO-004 and PO-006 (RECEIVED) can be billed, PR-001 can be approved or rejected,
 * low stock P-005 has no open PO yet, and V-001 / V-002 / V-003 get different ratings.
 */
public final class ProcurementSeedData {

    private ProcurementSeedData() {
    }

    public static List<Vendor> vendors() {
        return List.of(
                new Vendor("V-001", "Timber Supply Sdn Bhd", "orders@timbersupply.example"),
                new Vendor("V-002", "Besi Kuat Hardware", "sales@besikuat.example"),
                new Vendor("V-003", "Perabot Nusantara Trading", "sales@perabotnusantara.example"));
    }

    public static List<SupplierPrice> supplierPrices() {
        return List.of(
                new SupplierPrice("V-001", "P-001", Money.of("30.00"), 7),
                new SupplierPrice("V-001", "P-003", Money.of("13.00"), 7),
                new SupplierPrice("V-002", "P-002", Money.of("5.00"), 5),
                new SupplierPrice("V-002", "P-003", Money.of("12.50"), 3),
                new SupplierPrice("V-003", "P-004", Money.of("250.00"), 14),
                new SupplierPrice("V-003", "P-005", Money.of("1100.00"), 14));
    }

    public static List<PurchaseOrder> purchaseOrders() {
        return List.of(
                // Billed: BILL-001 in InvoicingSeedData (RM 4,800). On time.
                new PurchaseOrder("PO-001", "V-001", LocalDate.of(2026, 10, 27), LocalDate.of(2026, 11, 3),
                        PurchaseOrderStatus.BILLED,
                        List.of(new PurchaseOrderLine("P-001", "Oak Plank 2m", 160, 160, Money.of("30.00"))),
                        LocalDate.of(2026, 11, 3), null),
                // Draft for the low-stock Steel Bracket (300 max - 30 available = 270).
                new PurchaseOrder("PO-002", "V-002", LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 25),
                        PurchaseOrderStatus.DRAFT,
                        List.of(PurchaseOrderLine.of("P-002", "Steel Bracket", 270, Money.of("5.00"))),
                        null, null),
                // From approved requisition PR-002. Received on time, not billed yet.
                new PurchaseOrder("PO-003", "V-001", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 8),
                        PurchaseOrderStatus.RECEIVED,
                        List.of(new PurchaseOrderLine("P-001", "Oak Plank 2m", 100, 100, Money.of("30.00"))),
                        LocalDate.of(2026, 12, 8), "PR-002"),
                // Received 4 days late, not billed yet.
                new PurchaseOrder("PO-004", "V-002", LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 6),
                        PurchaseOrderStatus.RECEIVED,
                        List.of(new PurchaseOrderLine("P-003", "Wood Screw (box 100)", 40, 40, Money.of("12.50"))),
                        LocalDate.of(2026, 10, 10), null),
                // Confirmed, waiting for goods (due 16 Dec).
                new PurchaseOrder("PO-005", "V-003", LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 16),
                        PurchaseOrderStatus.CONFIRMED,
                        List.of(PurchaseOrderLine.of("P-004", "Office Chair", 20, Money.of("250.00"))),
                        null, null),
                // Received 1 day early, not billed yet.
                new PurchaseOrder("PO-006", "V-002", LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 15),
                        PurchaseOrderStatus.RECEIVED,
                        List.of(new PurchaseOrderLine("P-003", "Wood Screw (box 100)", 30, 30, Money.of("12.50"))),
                        LocalDate.of(2026, 11, 14), null));
    }

    public static List<PurchaseRequisition> requisitions() {
        return List.of(
                new PurchaseRequisition("PR-001", "P-003", 50, "Aiman (Warehouse)",
                        "Screws running low for the assembly line", LocalDate.of(2026, 12, 10),
                        RequisitionStatus.SUBMITTED, null, null, null),
                new PurchaseRequisition("PR-002", "P-001", 100, "Siti (Production)",
                        "Oak planks for the December table batch", LocalDate.of(2026, 11, 28),
                        RequisitionStatus.APPROVED, "Farid (Manager)", "Approved", "PO-003"),
                new PurchaseRequisition("PR-003", "P-004", 30, "Aiman (Warehouse)",
                        "Extra office chairs for showroom", LocalDate.of(2026, 12, 3),
                        RequisitionStatus.REJECTED, "Farid (Manager)", "PO-005 already brings 20 chairs", null));
    }

    public static void loadVendors(VendorRepository repository) {
        vendors().forEach(repository::save);
    }

    public static void loadPurchaseOrders(PurchaseOrderRepository repository) {
        purchaseOrders().forEach(repository::save);
    }

    public static void loadSupplierPrices(SupplierPriceRepository repository) {
        supplierPrices().forEach(repository::save);
    }

    public static void loadRequisitions(RequisitionRepository repository) {
        requisitions().forEach(repository::save);
    }

    /** Loads everything (used by OSGi and tests). */
    public static void load(PurchaseOrderRepository purchaseOrders, VendorRepository vendors,
                            RequisitionRepository requisitions, SupplierPriceRepository supplierPrices) {
        loadVendors(vendors);
        loadSupplierPrices(supplierPrices);
        loadPurchaseOrders(purchaseOrders);
        loadRequisitions(requisitions);
    }
}
