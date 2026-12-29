package com.ospringerp.inventory.osgi;

import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.inventory.core.view.InventoryView;

/**
 * Gogo shell commands. Each public method is one command; Gogo converts the arguments.
 * Output comes from the shared InventoryView, identical to the Spring menu.
 */
public class InventoryCommands {

    private final InventoryService service;

    public InventoryCommands(InventoryService service) {
        this.service = service;
    }

    /** {@code inventory:products} */
    public void products() {
        System.out.print(InventoryView.products(service.listProducts()));
    }

    /** {@code inventory:lowstock} */
    public void lowstock() {
        System.out.print(InventoryView.lowStock(service.lowStockProducts()));
    }

    /** {@code inventory:reserve P-001 5} */
    public void reserve(String productId, int qty) {
        try {
            System.out.print(InventoryView.reserved(service.reserveStock(productId, qty), qty));
        } catch (RuntimeException e) {
            System.out.print(InventoryView.error(e.getMessage()));
        }
    }
}
