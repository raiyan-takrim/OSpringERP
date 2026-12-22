package com.ospringerp.inventory.core.service;

import com.ospringerp.inventory.api.*;
import com.ospringerp.inventory.core.repository.*;
import com.ospringerp.inventory.core.seed.InventorySeedData;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class InventoryServiceImplTest {

    private InventoryServiceImpl service;

    @BeforeEach
    void setUp() {
        InMemoryProductRepository productRepository = new InMemoryProductRepository();
        InMemoryCategoryRepository categoryRepository = new InMemoryCategoryRepository();
        InMemoryMeasurementRepository measurementRepository = new InMemoryMeasurementRepository();
        InventorySeedData.load(productRepository, categoryRepository, measurementRepository);
        service = new InventoryServiceImpl(productRepository, categoryRepository, measurementRepository, new InMemoryDeliveryOrderRepository(), new InMemoryStockMovementRepository());
    }

    private InventoryServiceImpl emptyService() {
        return new InventoryServiceImpl(new InMemoryProductRepository(), new InMemoryCategoryRepository(),
                new InMemoryMeasurementRepository(), new InMemoryDeliveryOrderRepository(),
                new InMemoryStockMovementRepository());
    }

    @Test
    @DisplayName("TC-INV-01 list products returns all seed products ordered by id")
    void listProducts() {
        List<Product> products = service.listProducts();
        assertEquals(5, products.size());
        assertEquals("P-001", products.get(0).id());
    }

    @Test
    @DisplayName("TC-INV-02 list categories returns all seed categories ordered by id")
    void listCategories() {
        List<Category> categories = service.listCategories();
        assertEquals(3, categories.size());
        assertEquals("CAT-001", categories.get(0).id());
    }

    @Test
    @DisplayName("TC-INV-03 list measurements returns all seed measurements ordered by id")
    void listUoMs() {
        List<UnitOfMeasurement> measurements = service.listUoMs();
        assertEquals(2, measurements.size());
        assertEquals("MEA-001", measurements.get(0).id());
    }

    @Test
    @DisplayName("TC-INV-04 low-stock alert lists only products with available < min")
    void lowStock() {
        List<String> ids = service.lowStockProducts().stream().map(Product::id).toList();
        assertEquals(List.of("P-002", "P-005"), ids);
        assertTrue(service.lowStockProducts().stream().allMatch(Product::isLowStock));
    }

    @Test
    @DisplayName("TC-INV-05 reserve stock reduces available quantity")
    void reserveStock() {
        Product after = service.reserveStock("P-001", 5);
        assertEquals(15, after.qtyReserved());
        assertEquals(105, after.available());
        assertEquals(105, service.findProduct("P-001").orElseThrow().available());
    }

    @Test
    @DisplayName("TC-INV-06 reserve rejects quantity greater than available")
    void reserveInsufficient() {
        InsufficientStockException e =
                assertThrows(InsufficientStockException.class, () -> service.reserveStock("P-005", 4));
        assertEquals(3, e.available());
        assertEquals(2, service.findProduct("P-005").orElseThrow().qtyReserved(), "stock must be unchanged");
    }

    @ParameterizedTest(name = "qty = {0}")
    @ValueSource(ints = {0, -1})
    @DisplayName("TC-INV-07 reserve rejects quantity <= 0")
    void reserveRejectsNonPositive(int qty) {
        assertThrows(IllegalArgumentException.class, () -> service.reserveStock("P-001", qty));
    }

    @Test
    @DisplayName("TC-INV-08 reserve rejects unknown product")
    void reserveUnknownProduct() {
        assertThrows(ProductNotFoundException.class, () -> service.reserveStock("P-999", 1));
        assertFalse(service.findProduct("P-999").isPresent());
    }

    @Test
    @DisplayName("TC-INV-09 release reservation gives stock back and rejects releasing too much")
    void releaseReservation() {
        Product after = service.releaseReservation("P-001", 4); // seed: 10 reserved
        assertEquals(6, after.qtyReserved());
        assertThrows(IllegalArgumentException.class, () -> service.releaseReservation("P-001", 7));
        assertThrows(IllegalArgumentException.class, () -> service.releaseReservation("P-001", 0));
    }

    @Test
    @DisplayName("TC-INV-10 delivery order is READY and reserves everything when stock is enough")
    void deliveryOrderReady() {
        DeliveryOrder order = service.createDeliveryOrder("SO-002", "C-002", List.of(DeliveryLine.of("P-004", 6)));
        assertEquals("DO-001", order.id());
        assertEquals(DeliveryStatus.READY, order.status());
        assertEquals(10, service.findProduct("P-004").orElseThrow().qtyReserved()); // 4 + 6
        assertEquals(order, service.findDeliveryOrder("DO-001").orElseThrow());
    }

    @Test
    @DisplayName("TC-INV-11 delivery order reserves what is available and back-orders the rest")
    void deliveryOrderBackOrder() {
        DeliveryOrder order = service.createDeliveryOrder("SO-001", "C-001", List.of(DeliveryLine.of("P-005", 5)));
        assertEquals(DeliveryStatus.WAITING, order.status());
        assertEquals(3, order.lines().get(0).qtyReserved());
        assertEquals(2, order.lines().get(0).backOrderQty());
        assertEquals(0, service.findProduct("P-005").orElseThrow().available());
    }

    @Test
    @DisplayName("TC-INV-12 delivery order with an unknown product creates nothing")
    void deliveryOrderUnknownProduct() {
        assertThrows(ProductNotFoundException.class, () -> service.createDeliveryOrder("SO-009", "C-001",
                List.of(DeliveryLine.of("P-001", 1), DeliveryLine.of("P-999", 1))));
        assertEquals(10, service.findProduct("P-001").orElseThrow().qtyReserved(), "nothing reserved");
        assertTrue(service.findDeliveryOrder("DO-001").isEmpty());
    }

    @Test
    @DisplayName("TC-INV-13 process back-orders after receiving stock")
    void processBackOrders() {
        DeliveryOrder order = service.createDeliveryOrder("SO-001", "C-001", List.of(DeliveryLine.of("P-005", 10)));
        assertEquals(DeliveryStatus.WAITING, order.status());
        assertEquals(3, order.lines().get(0).qtyReserved());
        assertEquals(7, order.lines().get(0).backOrderQty());
        assertEquals(0, service.findProduct("P-005").orElseThrow().available());

        Product after = service.receiveStock("P-005", 10, "PO-001");
        assertEquals(15, after.qtyOnHand());
        assertEquals(3, after.available());
        Optional<DeliveryOrder> afterOrder = service.findDeliveryOrder(order.id());
        assertTrue(afterOrder.isPresent());
        assertEquals(DeliveryStatus.READY, afterOrder.get().status());
    }

    @Test
    @DisplayName("TC-INV-14 adjust stock with reason")
    void adjustStock() {
        StockMovement stockAdjustmentLog = service.adjustStock("P-001", 150, "Initial miscount of products");
        Optional<Product> product = service.findProduct("P-001");
        assertTrue(product.isPresent());
        assertEquals(150, product.get().qtyOnHand());
    }

    @Test
    @DisplayName("TC-INV-15 process back-orders after adjusting stock")
    void processBackOrdersAfterAdjustment() {
        DeliveryOrder order = service.createDeliveryOrder("SO-001", "C-001", List.of(DeliveryLine.of("P-005", 10)));
        assertEquals(DeliveryStatus.WAITING, order.status());
        assertEquals(3, order.lines().get(0).qtyReserved());
        assertEquals(7, order.lines().get(0).backOrderQty());
        assertEquals(0, service.findProduct("P-005").orElseThrow().available());

        service.adjustStock("P-005", 20, "Initial miscount of products");
        Optional<Product> product = service.findProduct("P-005");
        assertTrue(product.isPresent());
        assertEquals(20, product.get().qtyOnHand());
        assertEquals(8, product.get().available());
        Optional<DeliveryOrder> afterOrder = service.findDeliveryOrder(order.id());
        assertTrue(afterOrder.isPresent());
        assertEquals(DeliveryStatus.READY, afterOrder.get().status());
    }

    @Test
    @DisplayName("TC-INV-16 add product with existing category and unit of measurement")
    void addProduct() {
        Product added = service.addProduct("RM-BIRCH", "Birch Plank", "Raw Material", "pcs", 12, 2, 4, 30);

        assertEquals("P-006", added.id());
        assertEquals("RM-BIRCH", added.sku());
        assertEquals(12, added.qtyOnHand());
        assertEquals(6, service.listProducts().size());
    }

    @Test
    @DisplayName("TC-INV-17 add product rejects unknown category or unit of measurement")
    void addProductWithUnknownReferences() {
        assertEquals("Category does not exist", assertThrows(IllegalArgumentException.class,
                () -> service.addProduct("SKU-1", "Item", "Unknown", "pcs", 1, 0, 0, 5)).getMessage());
        assertEquals("Unit of measurement does not exist", assertThrows(IllegalArgumentException.class,
                () -> service.addProduct("SKU-2", "Item", "Raw Material", "unknown", 1, 0, 0, 5)).getMessage());
        assertEquals(5, service.listProducts().size());
    }

    @Test
    @DisplayName("TC-INV-18 update product fields while preserving current stock")
    void updateProduct() {
        Product updated = service.updateProduct("P-001", new ProductUpdate(
                Optional.of("SKU-UPDATED"), Optional.of("Updated plank"), Optional.of("Consumable"),
                Optional.of("box"), Optional.of(12), Optional.of(90)));

        assertEquals("SKU-UPDATED", updated.sku());
        assertEquals("Updated plank", updated.name());
        assertEquals("Consumable", updated.category());
        assertEquals("box", updated.uom());
        assertEquals(12, updated.minQty());
        assertEquals(90, updated.maxQty());
        assertEquals(120, updated.qtyOnHand());
        assertEquals(10, updated.qtyReserved());
    }

    @Test
    @DisplayName("TC-INV-19 update product rejects unknown product or category without changing it")
    void updateProductRejectsUnknownReferences() {
        Product original = service.findProduct("P-001").orElseThrow();
        assertThrows(IllegalArgumentException.class,
                () -> service.updateProduct("P-999", ProductUpdate.forName("Missing")));
        assertThrows(IllegalArgumentException.class,
                () -> service.updateProduct("P-001", ProductUpdate.forCategory("Unknown")));
        assertEquals(original, service.findProduct("P-001").orElseThrow());
    }

    @Test
    @DisplayName("TC-INV-20 add category creates a new category")
    void addCategory() {
        Category category = service.addCategory("Packaging");

        assertEquals("CAT-004", category.id());
        assertTrue(service.listCategories().contains(category));
    }

    @Test
    @DisplayName("TC-INV-21 add category rejects a duplicate name")
    void addDuplicateCategory() {
        assertThrows(IllegalArgumentException.class, () -> service.addCategory("Raw Material"));
        assertEquals(3, service.listCategories().size());
    }

    @Test
    @DisplayName("TC-INV-22 update category renames the category on its products")
    void updateCategory() {
        Category updated = service.updateCategory("CAT-001", "Materials");

        assertEquals("Materials", updated.name());
        assertEquals("Materials", service.findProduct("P-001").orElseThrow().category());
        assertEquals("Materials", service.findProduct("P-002").orElseThrow().category());
    }

    @Test
    @DisplayName("TC-INV-23 update category rejects a duplicate name or unknown category")
    void updateCategoryRejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> service.updateCategory("CAT-001", "Consumable"));
        assertThrows(IllegalArgumentException.class, () -> service.updateCategory("CAT-999", "Packaging"));
        assertEquals("Raw Material", service.findProduct("P-001").orElseThrow().category());
    }

    @Test
    @DisplayName("TC-INV-24 add unit of measurement creates a new unit")
    void addUoM() {
        UnitOfMeasurement unit = service.addUoM("pallet");

        assertEquals("MEA-003", unit.id());
        assertTrue(service.listUoMs().contains(unit));
    }

    @Test
    @DisplayName("TC-INV-25 add unit of measurement rejects a duplicate name")
    void addDuplicateUoM() {
        assertThrows(IllegalArgumentException.class, () -> service.addUoM("pcs"));
        assertEquals(2, service.listUoMs().size());
    }

    @Test
    @DisplayName("TC-INV-26 update unit of measurement renames the unit on its products")
    void updateUoM() {
        UnitOfMeasurement updated = service.updateUoM("MEA-001", "unit");

        assertEquals("unit", updated.name());
        assertEquals("unit", service.findProduct("P-001").orElseThrow().uom());
        assertEquals("unit", service.findProduct("P-002").orElseThrow().uom());
    }

    @Test
    @DisplayName("TC-INV-27 update unit of measurement rejects duplicate or unknown units")
    void updateUoMRejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> service.updateUoM("MEA-001", "box"));
        assertThrows(IllegalArgumentException.class, () -> service.updateUoM("MEA-999", "pallet"));
        assertEquals("pcs", service.findProduct("P-001").orElseThrow().uom());
    }

    @Test
    @DisplayName("TC-INV-28 stock adjustment records the quantity change and reason")
    void adjustStockRecordsMovement() {
        StockMovement movement = service.adjustStock("P-001", 150, "Cycle count");

        assertEquals(30, movement.movedQty());
        assertEquals("N/A", movement.sourceDocumentId());
        assertEquals("Stock-take: Cycle count", movement.reason());
        assertEquals(List.of(movement), service.viewStockMovementHistory());
    }

    @Test
    @DisplayName("TC-INV-29 stock adjustment rejects non-positive quantity or unknown product")
    void adjustStockRejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> service.adjustStock("P-001", 0, "Count"));
        assertThrows(ProductNotFoundException.class, () -> service.adjustStock("P-999", 10, "Count"));
        assertEquals(120, service.findProduct("P-001").orElseThrow().qtyOnHand());
        assertTrue(service.viewStockMovementHistory().isEmpty());
    }

    @Test
    @DisplayName("TC-INV-30 delivery order rejects missing lines without reserving stock")
    void deliveryOrderRejectsMissingLines() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createDeliveryOrder("SO-001", "C-001", List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> service.createDeliveryOrder("SO-001", "C-001", null));
        assertEquals(10, service.findProduct("P-001").orElseThrow().qtyReserved());
        assertTrue(service.listDeliveryOrders().isEmpty());
    }

    @Test
    @DisplayName("TC-INV-31 processing back-orders rejects an unknown product")
    void processBackOrdersRejectsUnknownProduct() {
        assertThrows(ProductNotFoundException.class, () -> service.processBackOrders("P-999"));
        assertTrue(service.listDeliveryOrders().isEmpty());
    }

    @Test
    @DisplayName("TC-INV-32 list delivery orders returns created orders")
    void listDeliveryOrders() {
        DeliveryOrder order = service.createDeliveryOrder("SO-002", "C-002",
                List.of(DeliveryLine.of("P-004", 2)));

        assertEquals(List.of(order), service.listDeliveryOrders());
    }

    @Test
    @DisplayName("TC-INV-33 receive stock increases on hand, clears a low-stock alert and adds a stock movement record")
    void receiveStock() {
        Product after = service.receiveStock("P-005", 10, "PO-001");
        assertEquals(15, after.qtyOnHand());
        assertEquals(13, after.available());
        assertFalse(after.isLowStock());
        assertTrue(service.viewStockMovementHistory().stream().anyMatch(stockMovement -> stockMovement.productId().equals("P-005")));
        assertThrows(IllegalArgumentException.class, () -> service.receiveStock("P-005", 0, "PO-001"));
        assertThrows(ProductNotFoundException.class, () -> service.receiveStock("P-999", 1, "PO-001"));
    }


    @Test
    @DisplayName("TC-INV-34 receive stock rejects non-positive quantity or unknown product")
    void receiveStockRejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> service.receiveStock("P-005", 0, "PO-001"));
        assertThrows(ProductNotFoundException.class, () -> service.receiveStock("P-999", 1, "PO-001"));
        assertEquals(5, service.findProduct("P-005").orElseThrow().qtyOnHand());
        assertTrue(service.viewStockMovementHistory().isEmpty());
    }

    @Test
    @DisplayName("TC-INV-35 listing products with no data returns an empty list")
    void listProductsWhenEmpty() {
        assertTrue(emptyService().listProducts().isEmpty());
    }

    @Test
    @DisplayName("TC-INV-36 listing categories with no data returns an empty list")
    void listCategoriesWhenEmpty() {
        assertTrue(emptyService().listCategories().isEmpty());
    }

    @Test
    @DisplayName("TC-INV-37 listing units of measurement with no data returns an empty list")
    void listUoMsWhenEmpty() {
        assertTrue(emptyService().listUoMs().isEmpty());
    }

    @Test
    @DisplayName("TC-INV-38 listing stock movements with no data returns an empty list")
    void listStockMovementsWhenEmpty() {
        assertTrue(emptyService().viewStockMovementHistory().isEmpty());
    }

    @Test
    @DisplayName("TC-INV-39 listing delivery orders with no data returns an empty list")
    void listDeliveryOrdersWhenEmpty() {
        assertTrue(emptyService().listDeliveryOrders().isEmpty());
    }

    @Test
    @DisplayName("TC-INV-40 low-stock query with no products returns an empty list")
    void lowStockWhenEmpty() {
        assertTrue(emptyService().lowStockProducts().isEmpty());
    }

    @Test
    @DisplayName("TC-INV-41 finding an unknown delivery order returns empty")
    void findUnknownDeliveryOrder() {
        assertTrue(service.findDeliveryOrder("DO-999").isEmpty());
    }

    @Test
    @DisplayName("TC-INV-42 product helper methods")
    void productHelpers() {
        Product p = new Product("X", "X", "X", "C", "pcs", 10, 7, 4, 20);
        assertEquals(3, p.available());
        assertTrue(p.isLowStock());
        assertThrows(IllegalArgumentException.class, () -> new Product("X", "X", "X", "C", "pcs", 1, 2, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Product("X", "X", "X", "C", "pcs", -1, 0, 0, 0));
    }
}
