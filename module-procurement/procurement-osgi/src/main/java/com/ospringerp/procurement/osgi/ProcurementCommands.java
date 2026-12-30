package com.ospringerp.procurement.osgi;

import com.ospringerp.procurement.api.ProcurementService;
import com.ospringerp.procurement.api.PurchaseOrderItem;
import com.ospringerp.procurement.api.PurchaseRequisition;
import com.ospringerp.procurement.core.view.ProcurementView;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Gogo shell commands for Procurement: one public method per command ({@code procurement:<name>}), one command per
 * Spring menu option. Gogo converts the arguments. All output comes from the shared {@link ProcurementView}, so it is
 * identical to the Spring menu; a rejected action prints {@code ERROR: ...} exactly like Spring.
 * <p>
 * To add a command: add a public method here, add its name to {@link #FUNCTIONS}, and a line to {@link #usage()}.
 */
public class ProcurementCommands {

    /** Registered as {@code osgi.command.function} by the activator. */
    static final String[] FUNCTIONS = {
        "usage",
        "list", "view", "create", "edit", "delete", "cancel", // UC1
        "confirm", "receive",                                // UC2
        "bill",                                              // UC3
        "requisitions", "submit", "approve", "reject",       // UC4
        "reorder",                                           // UC5
        "ratings",                                           // UC6
        "vendors"
    };

    private final ProcurementService service;
    /** Looked up on every call: Gogo gives each shell session its own System.out. */
    private final Supplier<PrintStream> out;

    public ProcurementCommands(ProcurementService service) {
        this(service, () -> System.out);
    }

    /** For tests: print to the given stream. */
    ProcurementCommands(ProcurementService service, Supplier<PrintStream> out) {
        this.service = Objects.requireNonNull(service, "service");
        this.out = Objects.requireNonNull(out, "out");
    }

    /**
     * {@code procurement:usage} - every command with an example. (Not called "help": a command named help would
     * replace Gogo's own {@code help}, which lists all commands.)
     */
    public void usage() {
        print("""
                Procurement commands (Spring menu option in brackets). Put names with spaces or ( ) in "double quotes".
                  procurement:list                                       [1] list purchase orders
                  procurement:view PO-005                                [2] view purchase order
                  procurement:create V-001 P-001 10 P-003 4              [3] create PO: vendor, then product/qty pairs
                  procurement:edit PO-007 P-001 20                       [4] set product quantity on a draft (0 removes)
                  procurement:delete PO-007                              [5] delete draft purchase order
                  procurement:cancel PO-005                              [6] cancel purchase order
                  procurement:confirm PO-002                             [7] confirm purchase order
                  procurement:receive PO-005 P-004 8                     [8] receive goods: product and quantity
                  procurement:receive PO-005                             [8] receive everything still expected
                  procurement:bill PO-003                                [9] create vendor bill from purchase order
                  procurement:requisitions                               [10] list purchase requisitions
                  procurement:submit P-002 100 "Aiman (Warehouse)" "Brackets for new racks"
                                                                         [11] submit: product, qty, your name, reason
                  procurement:approve PR-004 "Farid (Manager)"           [12] approve: creates a draft PO
                  procurement:reject PR-001 "Farid (Manager)" "No budget this month"
                                                                         [13] reject with a reason
                  procurement:reorder                                    [14] draft POs for low-stock items
                  procurement:ratings                                    [15] vendor performance ratings
                  procurement:vendors                                    [16] vendors and supplier price list
                """);
    }

    // ---------- UC1 Manage purchase orders ----------

    /** {@code procurement:list} */
    public void list() {
        run(() -> ProcurementView.list(service.listPurchaseOrders(), service.listVendors()));
    }

    /** {@code procurement:view PO-005} */
    public void view(String purchaseOrderId) {
        run(() -> ProcurementView.purchaseOrder(purchaseOrderId, service.findPurchaseOrder(purchaseOrderId),
                service.findVendorBill(purchaseOrderId), service.listVendors()));
    }

    /** {@code procurement:create V-001 P-001 10 P-003 4} - vendor, then one or more product/quantity pairs. */
    public void create(String vendorId, String... productQtyPairs) {
        run(() -> ProcurementView.created(service.createPurchaseOrder(vendorId, items(productQtyPairs)),
                service.listVendors()));
    }

    /** {@code procurement:edit PO-007 P-001 20} - 0 removes the line. */
    public void edit(String purchaseOrderId, String productId, int qty) {
        run(() -> ProcurementView.updated(service.setLineQuantity(purchaseOrderId, productId, qty),
                service.listVendors()));
    }

    /** {@code procurement:delete PO-007} */
    public void delete(String purchaseOrderId) {
        run(() -> {
            service.deletePurchaseOrder(purchaseOrderId);
            return ProcurementView.deleted(purchaseOrderId);
        });
    }

    /** {@code procurement:cancel PO-005} */
    public void cancel(String purchaseOrderId) {
        run(() -> ProcurementView.cancelled(service.cancelPurchaseOrder(purchaseOrderId)));
    }

    // ---------- UC2 Confirm purchase order and receive goods ----------

    /** {@code procurement:confirm PO-002} */
    public void confirm(String purchaseOrderId) {
        run(() -> ProcurementView.confirmed(service.confirmPurchaseOrder(purchaseOrderId)));
    }

    /** {@code procurement:receive PO-005 P-004 8} - receive a quantity of one product. */
    public void receive(String purchaseOrderId, String productId, int qty) {
        run(() -> ProcurementView.received(service.receiveGoods(purchaseOrderId, productId, qty),
                service.listVendors()));
    }

    /** {@code procurement:receive PO-005} - receive everything still expected. */
    public void receive(String purchaseOrderId) {
        run(() -> ProcurementView.received(service.receiveAllGoods(purchaseOrderId), service.listVendors()));
    }

    // ---------- UC3 Create vendor bill from purchase order ----------

    /** {@code procurement:bill PO-003} */
    public void bill(String purchaseOrderId) {
        run(() -> ProcurementView.billed(purchaseOrderId, service.createVendorBill(purchaseOrderId)));
    }

    // ---------- UC4 Submit and approve purchase requisition ----------

    /** {@code procurement:requisitions} */
    public void requisitions() {
        run(() -> ProcurementView.requisitions(service.listRequisitions()));
    }

    /** {@code procurement:submit P-002 100 "Aiman (Warehouse)" "Brackets for new racks"} */
    public void submit(String productId, int qty, String requestedBy, String reason) {
        run(() -> ProcurementView.submitted(service.submitRequisition(productId, qty, requestedBy, reason)));
    }

    /** {@code procurement:approve PR-004 "Farid (Manager)"} */
    public void approve(String requisitionId, String approvedBy) {
        run(() -> {
            PurchaseRequisition requisition = service.approveRequisition(requisitionId, approvedBy);
            return ProcurementView.approved(requisition, service.findPurchaseOrder(requisition.purchaseOrderId()),
                    service.listVendors());
        });
    }

    /** {@code procurement:reject PR-001 "Farid (Manager)" "No budget this month"} */
    public void reject(String requisitionId, String rejectedBy, String reason) {
        run(() -> ProcurementView.rejected(service.rejectRequisition(requisitionId, rejectedBy, reason)));
    }

    // ---------- UC5 Generate draft purchase orders for low-stock items ----------

    /** {@code procurement:reorder} */
    public void reorder() {
        run(() -> ProcurementView.lowStockReorder(service.generateLowStockPurchaseOrders(), service.listVendors()));
    }

    // ---------- UC6 Rate vendor performance by on-time delivery ----------

    /** {@code procurement:ratings} */
    public void ratings() {
        run(() -> ProcurementView.vendorRatings(service.rateVendors()));
    }

    // ---------- Vendors and supplier price list ----------

    /** {@code procurement:vendors} */
    public void vendors() {
        run(() -> ProcurementView.vendors(service.listVendors(), service.listSupplierPrices()));
    }

    // ---------- helpers ----------

    /** Prints the action's output, or {@code ERROR: ...} if the service rejects it (same as the Spring menu). */
    private void run(Supplier<String> action) {
        String text;
        try {
            text = action.get();
        } catch (RuntimeException e) {
            text = ProcurementView.error(e.getMessage());
        }
        print(text);
    }

    private void print(String text) {
        PrintStream stream = out.get();
        stream.print(text);
        stream.flush();
    }

    /** "P-001 10 P-003 4" to items; rejects an odd count or a quantity that is not a whole number. */
    static List<PurchaseOrderItem> items(String... productQtyPairs) {
        if (productQtyPairs == null || productQtyPairs.length == 0 || productQtyPairs.length % 2 != 0) {
            throw new IllegalArgumentException(
                    "Give product/quantity pairs, e.g. procurement:create V-001 P-001 10 P-003 4");
        }
        List<PurchaseOrderItem> items = new ArrayList<>();
        for (int i = 0; i < productQtyPairs.length; i += 2) {
            items.add(new PurchaseOrderItem(productQtyPairs[i], wholeNumber(productQtyPairs[i + 1])));
        }
        return items;
    }

    static int wholeNumber(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Quantity must be a whole number: " + value);
        }
    }
}
