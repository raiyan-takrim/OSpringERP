package com.ospringerp.sales.spring;

import com.ospringerp.common.console.ConsoleInput;
import com.ospringerp.common.console.ModuleMenu;
import com.ospringerp.sales.api.SalesService;
import com.ospringerp.sales.core.view.SalesView;
import java.io.PrintStream;
import org.springframework.stereotype.Component;

/** Sales sub-menu, collected automatically by the main menu. */
@Component
public class SalesMenu implements ModuleMenu {

    private final SalesService salesService;

    public SalesMenu(SalesService salesService) {
        this.salesService = salesService;
    }

    @Override
    public int order() {
        return 1;
    }

    @Override
    public String title() {
        return "Sales Order Management";
    }

    @Override
    public void open(ConsoleInput in, PrintStream out) {
        while (true) {
            out.println();
            out.println("--- " + title() + " ---");
            out.println("1. List sales orders");
            out.println("2. Check if stock can fulfil a quantity");
            out.println("0. Back");
            Integer choice = in.readInt("Choose: ");
            if (choice == null || choice == 0) {
                return;
            }
            switch (choice) {
                case 1 -> out.print(SalesView.orders(salesService.listOrders(), salesService.listCustomers()));
                case 2 -> check(in, out);
                default -> out.println("Unknown option.");
            }
        }
    }

    private void check(ConsoleInput in, PrintStream out) {
        String productId = in.readRequired("Product id (e.g. P-005): ");
        Integer qty = productId == null ? null : in.readInt("Quantity: ");
        if (qty == null) {
            return;
        }
        try {
            out.print(SalesView.fulfilment(salesService.canFulfil(productId, qty)));
        } catch (RuntimeException e) {
            out.print(SalesView.error(e.getMessage()));
        }
    }
}
