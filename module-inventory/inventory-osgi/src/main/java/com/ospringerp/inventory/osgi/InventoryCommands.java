package com.ospringerp.inventory.osgi;

import com.ospringerp.inventory.api.*;
import com.ospringerp.inventory.core.view.InventoryView;
import org.apache.felix.service.command.Descriptor;
import org.apache.felix.service.command.Parameter;

import java.util.Optional;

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

    /** {@code inventory:productAdd -s FG-STD-CHR -n "Standing Chair" -c "Finished Good" -u pcs -q 10 -r 3 --min 4 --max 30} */
    public void productAdd(@Descriptor("Unique SKU")
                           @Parameter(names = {"-s", "--sku"}, absentValue = Parameter.UNSPECIFIED) String sku,
                           @Descriptor("Product name")
                           @Parameter(names = {"-n", "--name"}, absentValue = Parameter.UNSPECIFIED) String name,
                           @Descriptor("Category name")
                           @Parameter(names = {"-c", "--category"}, absentValue = Parameter.UNSPECIFIED) String category,
                           @Descriptor("Unit of measurement")
                           @Parameter(names = {"-u", "--uom"}, absentValue = Parameter.UNSPECIFIED) String uom,
                           @Descriptor("Initial quantity on hand (default: 0)")
                           @Parameter(names = {"-q", "--qty"}, absentValue = "0") String qtyOnHand,
                           @Descriptor("Initial quantity reserved (default: 0)")
                           @Parameter(names = {"-r", "--reserved"}, absentValue = "0") String qtyReserved,
                           @Descriptor("Minimum stock threshold (default: 0)")
                           @Parameter(names = {"--min"}, absentValue = "0") String minQty,
                           @Descriptor("Maximum stock threshold (default: 0)")
                           @Parameter(names = {"--max"}, absentValue = "0") String maxQty) {
        try {
            Product addedProduct = service.addProduct(sku, name, category, uom, Integer.parseInt(qtyOnHand), Integer.parseInt(qtyReserved), Integer.parseInt(minQty), Integer.parseInt(maxQty));
            System.out.print("Product added: " + addedProduct.id());
        } catch (RuntimeException e) {
            System.out.print(InventoryView.error(e.getMessage()));
        }
    }

    /** {@code inventory:productUpdate --id P-006 -s FG-STD-DSK -n "Standing Desk"} */
    public void productUpdate(@Descriptor("Product ID")
                              @Parameter(names = {"--id"}, absentValue = Parameter.UNSPECIFIED) String id,
                              @Descriptor("Unique SKU")
                              @Parameter(names = {"-s", "--sku"}, absentValue = Parameter.UNSPECIFIED) String sku,
                              @Descriptor("Product name")
                              @Parameter(names = {"-n", "--name"}, absentValue = Parameter.UNSPECIFIED) String name,
                              @Descriptor("Category name or ID")
                              @Parameter(names = {"-c", "--category"}, absentValue = Parameter.UNSPECIFIED) String category,
                              @Descriptor("Unit of measurement")
                              @Parameter(names = {"-u", "--uom"}, absentValue = Parameter.UNSPECIFIED) String uom,
                              @Descriptor("Minimum stock threshold (default: 0)")
                              @Parameter(names = {"--min"}, absentValue = "0") String minQty,
                              @Descriptor("Maximum stock threshold (default: 0)")
                              @Parameter(names = {"--max"}, absentValue = "0") String maxQty) {
        try {
            ProductUpdate productUpdate = new ProductUpdate(
                    Optional.ofNullable(optional(sku)),
                    Optional.ofNullable(optional(name)),
                    Optional.ofNullable(optional(category)),
                    Optional.ofNullable(optional(uom)),
                    Optional.ofNullable(parseOptionalInt(minQty)),
                    Optional.ofNullable(parseOptionalInt(maxQty))
            );
            Product updatedProduct = service.updateProduct(id, productUpdate);
            System.out.print("Product updated: " + updatedProduct.id());
        } catch (RuntimeException e) {
            System.out.print(InventoryView.error(e.getMessage()));
        }
    }

    /** {@code inventory:categories} */
    public void categories() {
        System.out.print(InventoryView.categories(service.listCategories()));
    }

    /** {@code inventory:categoryAdd Food & Drinks} */
    public void categoryAdd(String name) {
        try {
            Category addedCategory = service.addCategory(name);
            System.out.print("Category added: " + addedCategory.id());
        } catch (RuntimeException e) {
            System.out.print(InventoryView.error(e.getMessage()));
        }
    }

    /** {@code inventory:categoryUpdate CAT-001 Fastener} */
    public void categoryUpdate(String id, String name) {
        try {
            Category updatedCategory = service.updateCategory(id, name);
            System.out.print("Category updated: " + updatedCategory.id());
        } catch (RuntimeException e) {
            System.out.print(InventoryView.error(e.getMessage()));
        }
    }

    /** {@code inventory:measurements} */
    public void measurements() {
        System.out.print(InventoryView.unitsOfMeasurement(service.listUoMs()));
    }

    /** {@code inventory:measurementAdd unit} */
    public void measurementAdd(String name) {
        try {
            UnitOfMeasurement addedMeasurement = service.addUoM(name);
            System.out.print("Measurement added: " + addedMeasurement.id());
        } catch (RuntimeException e) {
            System.out.print(InventoryView.error(e.getMessage()));
        }
    }

    /** {@code inventory:measurementUpdate MEA-001 sheet} */
    public void measurementUpdate(String id, String name) {
        try {
            UnitOfMeasurement updatedMeasurement = service.updateUoM(id, name);
            System.out.print("Measurement updated: " + updatedMeasurement.id());
        } catch (RuntimeException e) {
            System.out.print(InventoryView.error(e.getMessage()));
        }
    }

    /** {@code inventory:stockMovements} */
    public void stockMovements() {
        System.out.print(InventoryView.stockMovements(service.viewStockMovementHistory()));
    }

    /** {@code inventory:deliveryOrders} */
    public void deliveryOrders() {
        System.out.print(InventoryView.deliveryOrders(service.listDeliveryOrders()));
    }

    /** {@code inventory:adjustStock --id P-001 -q 10 -r "Miscount"} */
    public void adjustStock(@Descriptor("Product ID")
                            @Parameter(names = {"--id"}, absentValue = Parameter.UNSPECIFIED) String id,
                            @Descriptor("Counted product quantity")
                            @Parameter(names = {"-q", "--qty"}, absentValue = Parameter.UNSPECIFIED) String qty,
                            @Descriptor("Reason for adjustment")
                            @Parameter(names = {"-r", "--reason"}, absentValue = Parameter.UNSPECIFIED) String reason) {
        try {
            StockMovement stockMovement = service.adjustStock(id, Integer.parseInt(qty), reason);
            System.out.print(InventoryView.stockAdjusted(stockMovement, Integer.parseInt(qty)));
        } catch (RuntimeException e) {
            System.out.print(InventoryView.error(e.getMessage()));
        }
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

    private String optional(String value) {
        return (value == null || Parameter.UNSPECIFIED.equals(value)) ? null : value;
    }

    private Integer parseOptionalInt(String value) {
        String resolved = optional(value);
        return resolved == null ? null : Integer.parseInt(value);
    }
}