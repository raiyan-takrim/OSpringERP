package com.ospringerp.procurement.core.seed;

import com.ospringerp.common.Money;
import com.ospringerp.procurement.api.PurchaseOrder;
import com.ospringerp.procurement.api.Vendor;
import com.ospringerp.procurement.core.repository.PurchaseOrderRepository;
import com.ospringerp.procurement.core.repository.VendorRepository;
import java.time.LocalDate;
import java.util.List;

/** PLACEHOLDER - owner replaces: demo data (fictional). Vendor ids are also used by InvoicingSeedData. */
public final class ProcurementSeedData {

    private ProcurementSeedData() {
    }

    public static List<Vendor> vendors() {
        return List.of(
                new Vendor("V-001", "Timber Supply Sdn Bhd", "orders@timbersupply.example"),
                new Vendor("V-002", "Besi Kuat Hardware", "sales@besikuat.example"));
    }

    public static List<PurchaseOrder> purchaseOrders() {
        return List.of(
                new PurchaseOrder("PO-001", "V-001", LocalDate.of(2026, 11, 5), "CONFIRMED", Money.of("4800.00")),
                new PurchaseOrder("PO-002", "V-002", LocalDate.of(2026, 11, 20), "DRAFT", Money.of("1350.00")));
    }

    public static void loadVendors(VendorRepository repository) {
        vendors().forEach(repository::save);
    }

    public static void loadPurchaseOrders(PurchaseOrderRepository repository) {
        purchaseOrders().forEach(repository::save);
    }

    /** Loads vendors and purchase orders. */
    public static void load(PurchaseOrderRepository purchaseOrders, VendorRepository vendors) {
        loadVendors(vendors);
        loadPurchaseOrders(purchaseOrders);
    }
}
