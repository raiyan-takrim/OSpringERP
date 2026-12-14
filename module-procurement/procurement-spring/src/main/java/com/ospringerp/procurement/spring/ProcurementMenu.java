package com.ospringerp.procurement.spring;

import com.ospringerp.common.console.ConsoleInput;
import com.ospringerp.common.console.ModuleMenu;
import com.ospringerp.procurement.api.ProcurementService;
import com.ospringerp.procurement.core.view.ProcurementView;
import java.io.PrintStream;
import org.springframework.stereotype.Component;

/** Procurement sub-menu, collected automatically by the main menu. Keep title() and order() unchanged. */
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
            out.println("2. Vendors and supplier price list");
            out.println("0. Back");
            Integer choice = in.readInt("Choose: ");
            if (choice == null || choice == 0) {
                return;
            }
            if (choice == 1) {
                out.print(ProcurementView.list(service.listPurchaseOrders(), service.listVendors()));
            } else if (choice == 2) {
                out.print(ProcurementView.vendors(service.listVendors(), service.listSupplierPrices()));
            } else {
                out.println("Unknown option.");
            }
        }
    }
}
