package com.ospringerp.inventory.spring;

import com.ospringerp.common.console.ConsoleInput;
import com.ospringerp.common.console.ModuleMenu;
import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.inventory.core.view.InventoryView;
import java.io.PrintStream;
import org.springframework.stereotype.Component;

/** Inventory sub-menu. Picked up automatically by the main menu (it is a ModuleMenu bean). */
@Component
public class InventoryMenu implements ModuleMenu {

    private final InventoryService inventoryService;

    public InventoryMenu(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @Override
    public int order() {
        return 3;
    }

    @Override
    public String title() {
        return "Inventory & Warehouse Management";
    }

    @Override
    public void open(ConsoleInput in, PrintStream out) {
        while (true) {
            out.println();
            out.println("--- " + title() + " ---");
            out.println("1. List products");
            out.println("2. Low-stock alerts");
            out.println("3. Reserve stock");
            out.println("0. Back");
            Integer choice = in.readInt("Choose: ");
            if (choice == null || choice == 0) {
                return;
            }
            switch (choice) {
                case 1 -> out.print(InventoryView.products(inventoryService.listProducts()));
                case 2 -> out.print(InventoryView.lowStock(inventoryService.lowStockProducts()));
                case 3 -> reserve(in, out);
                default -> out.println("Unknown option.");
            }
        }
    }

    private void reserve(ConsoleInput in, PrintStream out) {
        String productId = in.readRequired("Product id (e.g. P-001): ");
        Integer qty = productId == null ? null : in.readInt("Quantity: ");
        if (qty == null) {
            return;
        }
        try {
            out.print(InventoryView.reserved(inventoryService.reserveStock(productId, qty), qty));
        } catch (RuntimeException e) {
            out.print(InventoryView.error(e.getMessage()));
        }
    }
}
