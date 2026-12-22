package com.ospringerp.inventory.spring;

import com.ospringerp.common.console.ConsoleInput;
import com.ospringerp.common.console.ModuleMenu;
import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.inventory.api.ProductUpdate;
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
            out.println("1. Products");
            out.println("2. Categories");
            out.println("3. Units of Measurement");
            out.println("4. View stock movement history");
            out.println("5. View Delivery Orders");
            out.println("6. Low-stock alerts");
            out.println("7. Adjust stock");
            out.println("8. Reserve stock");
            out.println("0. Back");
            Integer choice = in.readInt("Choose: ");
            if (choice == null || choice == 0) {
                return;
            }
            switch (choice) {
                case 1 -> productRoutes(in, out);
                case 2 -> categoryRoutes(in, out);
                case 3 -> measurementRoutes(in, out);
                case 4 -> out.print(InventoryView.stockMovements(inventoryService.viewStockMovementHistory()));
                case 5 -> out.print(InventoryView.deliveryOrders(inventoryService.listDeliveryOrders()));
                case 6 -> out.print(InventoryView.lowStock(inventoryService.lowStockProducts()));
                case 7 -> adjustStock(in, out);
                case 8 -> reserve(in, out);
                default -> out.println("Unknown option.");
            }
        }
    }

    private void productRoutes(ConsoleInput in, PrintStream out) {
        while (true) {
            out.println("--- Products ---");
            out.println("1. List products");
            out.println("2. Add product");
            out.println("3. Update product");
            out.println("0. Back");
            Integer choice = in.readInt("Choose: ");
            if (choice == null || choice == 0) {
                return;
            }
            switch (choice) {
                case 1 -> out.print(InventoryView.products(inventoryService.listProducts()));
                case 2 -> addProduct(in, out);
                case 3 -> updateProduct(in, out);
                default -> out.println("Unknown option.");
            }
        }
    }

    private void addProduct(ConsoleInput in, PrintStream out) {
        String sku = in.readRequired("SKU of product: ");
        String name = in.readRequired("Name of product: ");
        String category = in.readRequired("Category of product: ");
        String uom = in.readRequired("Unit of measurement: ");
        int qtyOnHand = Integer.parseInt(in.readRequired("Quantity on hand: "));
        int qtyReserved = Integer.parseInt(in.readRequired("Reserved quantity: "));
        int minQty = Integer.parseInt(in.readRequired("Minimum quantity (reorder point): "));
        int maxQty = Integer.parseInt(in.readRequired("Maximum quantity (target maximum stock level): "));
        while (true) {
            String confirmation = in.readRequired("Are you sure you want to add this product? (Y/N): ");
            if (confirmation.equals("Y")) {
                inventoryService.addProduct(sku, name, category, uom, qtyOnHand, qtyReserved, minQty, maxQty);
                out.println("You have successfully added a product.");
                return;
            } else if (confirmation.equals("N")) {
                return;
            } else {
                out.println("Invalid command, Y/N only.");
            }
        }
    }

    private void updateProduct(ConsoleInput in, PrintStream out) {
        String productId = in.readRequired("Product id to update (e.g. P-001): ");
        String valueToUpdate = "";
        try {
            out.println("--- What would you like to update? ---");
            out.println("1. SKU");
            out.println("2. Name");
            out.println("3. Category");
            out.println("4. Unit of Measurement");
            out.println("5. Minimum quantity");
            out.println("6. Maximum quantity");
            out.println("0. Back");
            Integer choice = in.readInt("Choose: ");
            if (choice == null || choice == 0) {
                return;
            }
            switch (choice) {
                case 1 -> valueToUpdate = "SKU";
                case 2 -> valueToUpdate = "name";
                case 3 -> valueToUpdate = "category";
                case 4 -> valueToUpdate = "unit of measurement";
                case 5 -> valueToUpdate = "minQty";
                case 6 -> valueToUpdate = "maxQty";
                default -> out.println("Unknown option.");
            }
            String updatedValue = in.readRequired("Enter new value for " + valueToUpdate + ": ");
            int updatedInt = -1;
            if (valueToUpdate.equals("minQty") || valueToUpdate.equals("maxQty")) {
                updatedInt = Integer.parseInt(updatedValue);
            }
            while (true) {
                String confirmation = in.readRequired("Are you sure you want to update this value? (Y/N): ");
                if (confirmation.equals("Y")) {
                    ProductUpdate payload;
                    switch (valueToUpdate) {
                        case "SKU" -> payload = ProductUpdate.forSKU(updatedValue);
                        case "name" -> payload = ProductUpdate.forName(updatedValue);
                        case "category" -> payload = ProductUpdate.forCategory(updatedValue);
                        case "unit of measurement" -> payload = ProductUpdate.forUoM(updatedValue);
                        case "minQty" -> payload = ProductUpdate.forMinQty(updatedInt);
                        case "maxQty" -> payload = ProductUpdate.forMaxQty(updatedInt);
                        default -> {
                            out.println("Invalid field to update");
                            return;
                        }
                    }
                    inventoryService.updateProduct(productId, payload);
                    out.println("You have successfully updated a product.");
                    return;
                } else if (confirmation.equals("N")) {
                    return;
                } else {
                    out.println("Invalid command, Y/N only.");
                }
            }
        } catch (RuntimeException e) {
            out.print(InventoryView.error(e.getMessage()));
        }
    }

    private void categoryRoutes(ConsoleInput in, PrintStream out) {
        while (true) {
            out.println("--- Categories ---");
            out.println("1. List categories");
            out.println("2. Add category");
            out.println("3. Update category");
            out.println("0. Back");
            Integer choice = in.readInt("Choose: ");
            if (choice == null || choice == 0) {
                return;
            }
            switch (choice) {
                case 1 -> out.print(InventoryView.categories(inventoryService.listCategories()));
                case 2 -> addCategory(in, out);
                case 3 -> updateCategory(in, out);
                default -> out.println("Unknown option.");
            }
        }
    }

    private void addCategory(ConsoleInput in, PrintStream out) {
        String name = in.readRequired("Name of category: ");
        while (true) {
            String confirmation = in.readRequired("Are you sure you want to add this category? (Y/N): ");
            if (confirmation.equals("Y")) {
                inventoryService.addCategory(name);
                out.println("You have successfully added a category.");
                return;
            } else if (confirmation.equals("N")) {
                return;
            } else {
                out.println("Invalid command, Y/N only.");
            }
        }
    }

    private void updateCategory(ConsoleInput in, PrintStream out) {
        String categoryId = in.readRequired("Category id to update (e.g. CAT-001): ");
        String valueToUpdate = "";
        try {
            String name = in.readRequired("Updated category name: ");
            while (true) {
                String confirmation = in.readRequired("Are you sure you want to update this category name? (Y/N): ");
                if (confirmation.equals("Y")) {
                    inventoryService.updateCategory(categoryId, name);
                    out.println("You have successfully updated a category.");
                    return;
                } else if (confirmation.equals("N")) {
                    return;
                } else {
                    out.println("Invalid command, Y/N only.");
                }
            }
        } catch (RuntimeException e) {
            out.print(InventoryView.error(e.getMessage()));
        }
    }

    private void measurementRoutes(ConsoleInput in, PrintStream out) {
        while (true) {
            out.println("--- Units of Measurements ---");
            out.println("1. List units of measurements");
            out.println("2. Add units of measurements");
            out.println("3. Update units of measurements");
            out.println("0. Back");
            Integer choice = in.readInt("Choose: ");
            if (choice == null || choice == 0) {
                return;
            }
            switch (choice) {
                case 1 -> out.print(InventoryView.unitsOfMeasurement(inventoryService.listUoMs()));
                case 2 -> addMeasurements(in, out);
                case 3 -> updateMeasurements(in, out);
                default -> out.println("Unknown option.");
            }
        }
    }

    private void addMeasurements(ConsoleInput in, PrintStream out) {
        String name = in.readRequired("Name of measurement: ");
        while (true) {
            String confirmation = in.readRequired("Are you sure you want to add this unit of measurement? (Y/N): ");
            if (confirmation.equals("Y")) {
                inventoryService.addUoM(name);
                out.println("You have successfully added a unit of measurement.");
                return;
            } else if (confirmation.equals("N")) {
                return;
            } else {
                out.println("Invalid command, Y/N only.");
            }
        }
    }

    private void updateMeasurements(ConsoleInput in, PrintStream out) {
        String uomId = in.readRequired("Unit of measurement id to update (e.g. CAT-001): ");
        String valueToUpdate = "";
        try {
            String name = in.readRequired("Updated measurement name: ");
            while (true) {
                String confirmation = in.readRequired("Are you sure you want to update this measurement name? (Y/N): ");
                if (confirmation.equals("Y")) {
                    inventoryService.updateUoM(uomId, name);
                    out.println("You have successfully updated a unit of measurement.");
                    return;
                } else if (confirmation.equals("N")) {
                    return;
                } else {
                    out.println("Invalid command, Y/N only.");
                }
            }
        } catch (RuntimeException e) {
            out.print(InventoryView.error(e.getMessage()));
        }
    }

    private void adjustStock(ConsoleInput in, PrintStream out) {
        String productId = in.readRequired("Product id to adjust (e.g. P-001): ");
        Integer qty = productId == null ? null : in.readInt("New stock quantity: ");
        if (qty == null || qty < 0) {
            return;
        }
        String reason = in.readRequired("Reason for adjustment: ");
        try {
            out.print(InventoryView.stockAdjusted(inventoryService.adjustStock(productId, qty, reason), qty));
        } catch (RuntimeException e) {
            out.print(InventoryView.error(e.getMessage()));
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
