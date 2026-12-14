package com.ospringerp.inventory.core.view;

import com.ospringerp.common.ConsoleTable;
import com.ospringerp.inventory.api.Product;
import java.util.List;

/**
 * All Inventory console output. The Spring menu and the OSGi Gogo commands BOTH print these
 * strings, so the same use case gives identical output in both runtimes.
 */
public final class InventoryView {

    private InventoryView() {
    }

    public static String products(List<Product> products) {
        ConsoleTable table = new ConsoleTable(
                "ID", "SKU", "Name", "Category", "UoM", "On Hand", "Reserved", "Available", "Min", "Max");
        for (Product p : products) {
            table.addRow(p.id(), p.sku(), p.name(), p.category(), p.uom(),
                    p.qtyOnHand(), p.qtyReserved(), p.available(), p.minQty(), p.maxQty());
        }
        return "Products\n" + table.render();
    }

    public static String lowStock(List<Product> lowStock) {
        if (lowStock.isEmpty()) {
            return "Low-stock alerts: none - all products are at or above minimum.\n";
        }
        ConsoleTable table = new ConsoleTable("ID", "Name", "Available", "Min", "Suggested Order");
        for (Product p : lowStock) {
            table.addRow(p.id(), p.name(), p.available(), p.minQty(), Math.max(0, p.maxQty() - p.available()));
        }
        return "Low-stock alerts (" + lowStock.size() + ")\n" + table.render();
    }

    public static String reserved(Product product, int qty) {
        return String.format("Reserved %d %s of %s (%s). Available now: %d%n",
                qty, product.uom(), product.id(), product.name(), product.available());
    }

    public static String error(String message) {
        return "ERROR: " + message + System.lineSeparator();
    }
}
