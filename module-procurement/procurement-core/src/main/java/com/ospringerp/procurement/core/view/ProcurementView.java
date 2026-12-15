package com.ospringerp.procurement.core.view;

import com.ospringerp.common.ConsoleTable;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.procurement.api.LowStockReorderResult;
import com.ospringerp.procurement.api.PurchaseOrder;
import com.ospringerp.procurement.api.PurchaseOrderLine;
import com.ospringerp.procurement.api.PurchaseRequisition;
import com.ospringerp.procurement.api.SupplierPrice;
import com.ospringerp.procurement.api.Vendor;
import com.ospringerp.procurement.api.VendorRating;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** All Procurement console output, shared by the Spring menu and the Gogo commands. */
public final class ProcurementView {

    private ProcurementView() {
    }

    public static String list(List<PurchaseOrder> items, List<Vendor> vendors) {
        Map<String, String> names = vendorNames(vendors);
        ConsoleTable table = new ConsoleTable("ID", "Vendor", "Order Date", "Expected", "Status", "Total");
        for (PurchaseOrder po : items) {
            table.addRow(po.id(), vendorLabel(po.vendorId(), names), po.orderDate(), po.expectedDate(),
                    po.status(), po.total());
        }
        return "Purchase orders\n" + table.render();
    }

    /** Header and lines of one purchase order. */
    public static String detail(PurchaseOrder po, List<Vendor> vendors) {
        StringBuilder sb = new StringBuilder();
        sb.append("Purchase order ").append(po.id()).append(" [").append(po.status()).append("]\n");
        sb.append("Vendor:   ").append(vendorLabel(po.vendorId(), vendorNames(vendors))).append('\n');
        sb.append("Ordered:  ").append(po.orderDate()).append("   Expected: ").append(po.expectedDate());
        if (po.receivedDate() != null) {
            sb.append("   Received: ").append(po.receivedDate());
        }
        sb.append('\n');
        if (po.requisitionId() != null) {
            sb.append("From requisition: ").append(po.requisitionId()).append('\n');
        }
        ConsoleTable table = new ConsoleTable("Product", "Name", "Ordered", "Received", "Unit Price", "Line Total");
        for (PurchaseOrderLine line : po.lines()) {
            table.addRow(line.productId(), line.productName(), line.qtyOrdered(), line.qtyReceived(),
                    line.unitPrice(), line.lineTotal());
        }
        sb.append(table.render());
        sb.append("Total: ").append(po.total()).append('\n');
        return sb.toString();
    }

    /** One-line summary of the vendor bill created from a purchase order. */
    public static String vendorBill(Invoice bill) {
        return "Vendor bill: " + bill.id() + " [" + bill.status() + "] " + bill.amount()
                + ", due " + bill.dueDate() + ", amount due " + bill.amountDue() + "\n";
    }

    /** All purchase requisitions with their decision and the PO created on approval. */
    public static String requisitions(List<PurchaseRequisition> requisitions) {
        ConsoleTable table = new ConsoleTable("ID", "Product", "Qty", "Requested By", "Date", "Reason", "Status",
                "Decided By", "Decision Note", "PO");
        for (PurchaseRequisition r : requisitions) {
            table.addRow(r.id(), r.productId(), r.qty(), r.requestedBy(), r.requestDate(), r.reason(), r.status(),
                    orDash(r.decidedBy()), orDash(r.decisionNote()), orDash(r.purchaseOrderId()));
        }
        return "Purchase requisitions\n" + table.render();
    }

    private static String orDash(String value) {
        return value == null ? "-" : value;
    }

    /** Draft purchase orders created for low-stock items, and the products that were skipped. */
    public static String lowStockReorder(LowStockReorderResult result, List<Vendor> vendors) {
        StringBuilder sb = new StringBuilder();
        if (result.createdOrders().isEmpty()) {
            sb.append("No new purchase orders created.\n");
        } else {
            sb.append("Created ").append(result.createdOrders().size()).append(" draft purchase order(s):\n");
            result.createdOrders().forEach(po -> sb.append(detail(po, vendors)));
        }
        if (!result.skippedProducts().isEmpty()) {
            sb.append("Skipped low-stock products:\n");
            result.skippedProducts().forEach(line -> sb.append("  - ").append(line).append('\n'));
        }
        return sb.toString();
    }

    /** Vendor performance table (on-time delivery). */
    public static String vendorRatings(List<VendorRating> ratings) {
        ConsoleTable table = new ConsoleTable("Vendor", "Received POs", "On Time", "On-Time %", "Avg Days Late",
                "Overdue Open POs", "Rating");
        for (VendorRating r : ratings) {
            table.addRow(r.vendorId() + " " + r.vendorName(), r.receivedOrders(), r.onTimeOrders(),
                    r.receivedOrders() == 0 ? "-" : r.onTimePercent() + "%",
                    String.format(Locale.ROOT, "%.1f", r.averageDaysLate()), r.overdueOpenOrders(), r.grade());
        }
        return "Vendor performance (on-time delivery)\n" + table.render()
                + "Rating: A >= 90% on time, B >= 75%, C >= 50%, D below 50%.\n";
    }

    /** Vendors, followed by the supplier price list. */
    public static String vendors(List<Vendor> vendors, List<SupplierPrice> prices) {
        ConsoleTable vendorTable = new ConsoleTable("ID", "Name", "Contact Email");
        for (Vendor v : vendors) {
            vendorTable.addRow(v.id(), v.name(), v.contactEmail());
        }
        Map<String, String> names = vendorNames(vendors);
        ConsoleTable priceTable = new ConsoleTable("Vendor", "Product", "Unit Price", "Lead Time (days)");
        for (SupplierPrice p : prices) {
            priceTable.addRow(vendorLabel(p.vendorId(), names), p.productId(), p.unitPrice(), p.leadTimeDays());
        }
        return "Vendors\n" + vendorTable.render() + "Supplier price list\n" + priceTable.render();
    }

    // ---------- Messages shared by the Spring menu and the Gogo commands (identical output) ----------

    public static String error(String message) {
        return "ERROR: " + message + "\n";
    }

    /** UC1 view: the PO, plus its vendor bill if it has one; or an error for an unknown id. */
    public static String purchaseOrder(String purchaseOrderId, Optional<PurchaseOrder> po, Optional<Invoice> bill,
                                       List<Vendor> vendors) {
        if (po.isEmpty()) {
            return error("Unknown purchase order: " + purchaseOrderId);
        }
        return detail(po.get(), vendors) + bill.map(ProcurementView::vendorBill).orElse("");
    }

    public static String created(PurchaseOrder po, List<Vendor> vendors) {
        return "Created " + po.id() + " (DRAFT).\n" + detail(po, vendors);
    }

    public static String updated(PurchaseOrder po, List<Vendor> vendors) {
        return "Updated " + po.id() + ".\n" + detail(po, vendors);
    }

    public static String deleted(String purchaseOrderId) {
        return "Deleted " + purchaseOrderId + ".\n";
    }

    public static String cancelled(PurchaseOrder po) {
        return "Cancelled " + po.id() + ".\n";
    }

    public static String confirmed(PurchaseOrder po) {
        return "Confirmed " + po.id() + ". Expected delivery: " + po.expectedDate() + ".\n";
    }

    public static String received(PurchaseOrder po, List<Vendor> vendors) {
        return "Goods received; stock updated. " + po.id() + " is now " + po.status() + ".\n" + detail(po, vendors);
    }

    public static String billed(String purchaseOrderId, Invoice bill) {
        return "Created vendor bill " + bill.id() + " in Invoicing. " + purchaseOrderId + " is now BILLED.\n"
                + vendorBill(bill);
    }

    public static String submitted(PurchaseRequisition requisition) {
        return "Submitted " + requisition.id() + " for approval.\n";
    }

    /** Approval message, followed by the draft purchase order it created. */
    public static String approved(PurchaseRequisition requisition, Optional<PurchaseOrder> po, List<Vendor> vendors) {
        return "Approved " + requisition.id() + ". Draft purchase order " + requisition.purchaseOrderId()
                + " created.\n" + po.map(p -> detail(p, vendors)).orElse("");
    }

    public static String rejected(PurchaseRequisition requisition) {
        return "Rejected " + requisition.id() + ".\n";
    }

    static Map<String, String> vendorNames(List<Vendor> vendors) {
        return vendors.stream().collect(Collectors.toMap(Vendor::id, Vendor::name, (a, b) -> a));
    }

    static String vendorLabel(String vendorId, Map<String, String> names) {
        return vendorId + " " + names.getOrDefault(vendorId, "(unknown)");
    }
}
