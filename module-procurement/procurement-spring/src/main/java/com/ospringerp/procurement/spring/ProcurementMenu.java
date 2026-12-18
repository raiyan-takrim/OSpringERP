package com.ospringerp.procurement.spring;

import com.ospringerp.common.console.ConsoleInput;
import com.ospringerp.common.console.ModuleMenu;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.procurement.api.ProcurementService;
import com.ospringerp.procurement.api.PurchaseOrder;
import com.ospringerp.procurement.api.PurchaseOrderItem;
import com.ospringerp.procurement.api.PurchaseRequisition;
import com.ospringerp.procurement.core.view.ProcurementView;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Procurement sub-menu, collected automatically by the main menu. Keep title() and order() unchanged.
 * All business rules live in ProcurementService; this class only reads input and prints the shared views.
 */
@Component
public class ProcurementMenu implements ModuleMenu {

    private final ProcurementService service;

    public ProcurementMenu(ProcurementService service) {
        this.service = service;
    }

    @Override
    public int order() {
        return 2;
    }

    @Override
    public String title() {
        return "Procurement Management";
    }

    @Override
    public void open(ConsoleInput in, PrintStream out) {
        while (true) {
            out.println();
            out.println("--- " + title() + " ---");
            out.println("1. List purchase orders");
            out.println("2. View purchase order");
            out.println("3. Create purchase order");
            out.println("4. Edit draft purchase order (set product quantity)");
            out.println("5. Delete draft purchase order");
            out.println("6. Cancel purchase order");
            out.println("7. Confirm purchase order");
            out.println("8. Receive goods");
            out.println("9. Create vendor bill from purchase order");
            out.println("10. List purchase requisitions");
            out.println("11. Submit purchase requisition");
            out.println("12. Approve purchase requisition");
            out.println("13. Reject purchase requisition");
            out.println("14. Generate draft purchase orders for low-stock items");
            out.println("15. Vendor performance ratings");
            out.println("16. Vendors and supplier price list");
            out.println("0. Back");
            Integer choice = in.readInt("Choose: ");
            if (choice == null || choice == 0) {
                return;
            }
            try {
                switch (choice) {
                    case 1 -> out.print(ProcurementView.list(service.listPurchaseOrders(), service.listVendors()));
                    case 2 -> viewPurchaseOrder(in, out);
                    case 3 -> createPurchaseOrder(in, out);
                    case 4 -> editPurchaseOrder(in, out);
                    case 5 -> deletePurchaseOrder(in, out);
                    case 6 -> cancelPurchaseOrder(in, out);
                    case 7 -> confirmPurchaseOrder(in, out);
                    case 8 -> receiveGoods(in, out);
                    case 9 -> createVendorBill(in, out);
                    case 10 -> out.print(ProcurementView.requisitions(service.listRequisitions()));
                    case 11 -> submitRequisition(in, out);
                    case 12 -> approveRequisition(in, out);
                    case 13 -> rejectRequisition(in, out);
                    case 14 -> out.print(ProcurementView.lowStockReorder(
                            service.generateLowStockPurchaseOrders(), service.listVendors()));
                    case 15 -> out.print(ProcurementView.vendorRatings(service.rateVendors()));
                    case 16 -> out.print(ProcurementView.vendors(service.listVendors(), service.listSupplierPrices()));
                    default -> out.println("Unknown option.");
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                out.println("ERROR: " + e.getMessage());
            }
        }
    }

    private void viewPurchaseOrder(ConsoleInput in, PrintStream out) {
        String id = in.readRequired("Purchase order id: ");
        if (id == null) {
            return;
        }
        service.findPurchaseOrder(id).ifPresentOrElse(
                po -> {
                    out.print(ProcurementView.detail(po, service.listVendors()));
                    service.findVendorBill(po.id()).ifPresent(bill -> out.print(ProcurementView.vendorBill(bill)));
                },
                () -> out.println("ERROR: Unknown purchase order: " + id));
    }

    private void createPurchaseOrder(ConsoleInput in, PrintStream out) {
        String vendorId = in.readRequired("Vendor id: ");
        if (vendorId == null) {
            return;
        }
        List<PurchaseOrderItem> items = new ArrayList<>();
        while (true) {
            String productId = in.readLine("Product id (blank to finish): ");
            if (productId == null) {
                return;
            }
            if (productId.isEmpty()) {
                break;
            }
            Integer qty = in.readInt("Quantity: ");
            if (qty == null) {
                return;
            }
            items.add(new PurchaseOrderItem(productId, qty));
        }
        PurchaseOrder po = service.createPurchaseOrder(vendorId, items);
        out.println("Created " + po.id() + " (DRAFT).");
        out.print(ProcurementView.detail(po, service.listVendors()));
    }

    private void editPurchaseOrder(ConsoleInput in, PrintStream out) {
        String id = in.readRequired("Purchase order id: ");
        String productId = id == null ? null : in.readRequired("Product id: ");
        Integer qty = productId == null ? null : in.readInt("New quantity (0 removes the line): ");
        if (qty == null) {
            return;
        }
        PurchaseOrder po = service.setLineQuantity(id, productId, qty);
        out.println("Updated " + po.id() + ".");
        out.print(ProcurementView.detail(po, service.listVendors()));
    }

    private void deletePurchaseOrder(ConsoleInput in, PrintStream out) {
        String id = in.readRequired("Purchase order id: ");
        if (id == null) {
            return;
        }
        service.deletePurchaseOrder(id);
        out.println("Deleted " + id + ".");
    }

    private void confirmPurchaseOrder(ConsoleInput in, PrintStream out) {
        String id = in.readRequired("Purchase order id: ");
        if (id == null) {
            return;
        }
        PurchaseOrder po = service.confirmPurchaseOrder(id);
        out.println("Confirmed " + po.id() + ". Expected delivery: " + po.expectedDate() + ".");
    }

    private void receiveGoods(ConsoleInput in, PrintStream out) {
        String id = in.readRequired("Purchase order id: ");
        if (id == null) {
            return;
        }
        String productId = in.readLine("Product id (blank = receive everything still expected): ");
        if (productId == null) {
            return;
        }
        PurchaseOrder po;
        if (productId.isEmpty()) {
            po = service.receiveAllGoods(id);
        } else {
            Integer qty = in.readInt("Quantity received: ");
            if (qty == null) {
                return;
            }
            po = service.receiveGoods(id, productId, qty);
        }
        out.println("Goods received; stock updated. " + po.id() + " is now " + po.status() + ".");
        out.print(ProcurementView.detail(po, service.listVendors()));
    }

    private void createVendorBill(ConsoleInput in, PrintStream out) {
        String id = in.readRequired("Purchase order id: ");
        if (id == null) {
            return;
        }
        Invoice bill = service.createVendorBill(id);
        out.println("Created vendor bill " + bill.id() + " in Invoicing. " + id + " is now BILLED.");
        out.print(ProcurementView.vendorBill(bill));
    }

    private void submitRequisition(ConsoleInput in, PrintStream out) {
        String productId = in.readRequired("Product id: ");
        Integer qty = productId == null ? null : in.readInt("Quantity: ");
        String requestedBy = qty == null ? null : in.readRequired("Your name: ");
        String reason = requestedBy == null ? null : in.readRequired("Reason: ");
        if (reason == null) {
            return;
        }
        PurchaseRequisition requisition = service.submitRequisition(productId, qty, requestedBy, reason);
        out.println("Submitted " + requisition.id() + " for approval.");
    }

    private void approveRequisition(ConsoleInput in, PrintStream out) {
        String id = in.readRequired("Requisition id: ");
        String approver = id == null ? null : in.readRequired("Approver name: ");
        if (approver == null) {
            return;
        }
        PurchaseRequisition requisition = service.approveRequisition(id, approver);
        out.println("Approved " + requisition.id() + ". Draft purchase order " + requisition.purchaseOrderId()
                + " created.");
        service.findPurchaseOrder(requisition.purchaseOrderId())
                .ifPresent(po -> out.print(ProcurementView.detail(po, service.listVendors())));
    }

    private void rejectRequisition(ConsoleInput in, PrintStream out) {
        String id = in.readRequired("Requisition id: ");
        String rejecter = id == null ? null : in.readRequired("Approver name: ");
        String reason = rejecter == null ? null : in.readRequired("Reason for rejection: ");
        if (reason == null) {
            return;
        }
        PurchaseRequisition requisition = service.rejectRequisition(id, rejecter, reason);
        out.println("Rejected " + requisition.id() + ".");
    }

    private void cancelPurchaseOrder(ConsoleInput in, PrintStream out) {
        String id = in.readRequired("Purchase order id: ");
        if (id == null) {
            return;
        }
        PurchaseOrder po = service.cancelPurchaseOrder(id);
        out.println("Cancelled " + po.id() + ".");
    }
}
