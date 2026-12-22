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
    @DisplayName("TC-INV-09 receive stock increases on hand, clears a low-stock alert and adds a stock movement record")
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
    @DisplayName("TC-INV-10 release reservation gives stock back and rejects releasing too much")
    void releaseReservation() {
        Product after = service.releaseReservation("P-001", 4); // seed: 10 reserved
        assertEquals(6, after.qtyReserved());
        assertThrows(IllegalArgumentException.class, () -> service.releaseReservation("P-001", 7));
        assertThrows(IllegalArgumentException.class, () -> service.releaseReservation("P-001", 0));
    }

    @Test
    @DisplayName("TC-INV-11 delivery order is READY and reserves everything when stock is enough")
    void deliveryOrderReady() {
        DeliveryOrder order = service.createDeliveryOrder("SO-002", "C-002", List.of(DeliveryLine.of("P-004", 6)));
        assertEquals("DO-001", order.id());
        assertEquals(DeliveryStatus.READY, order.status());
        assertEquals(10, service.findProduct("P-004").orElseThrow().qtyReserved()); // 4 + 6
        assertEquals(order, service.findDeliveryOrder("DO-001").orElseThrow());
    }

    @Test
    @DisplayName("TC-INV-12 delivery order reserves what is available and back-orders the rest")
    void deliveryOrderBackOrder() {
        DeliveryOrder order = service.createDeliveryOrder("SO-001", "C-001", List.of(DeliveryLine.of("P-005", 5)));
        assertEquals(DeliveryStatus.WAITING, order.status());
        assertEquals(3, order.lines().get(0).qtyReserved());
        assertEquals(2, order.lines().get(0).backOrderQty());
        assertEquals(0, service.findProduct("P-005").orElseThrow().available());
    }

    @Test
    @DisplayName("TC-INV-13 delivery order with an unknown product creates nothing")
    void deliveryOrderUnknownProduct() {
        assertThrows(ProductNotFoundException.class, () -> service.createDeliveryOrder("SO-009", "C-001",
                List.of(DeliveryLine.of("P-001", 1), DeliveryLine.of("P-999", 1))));
        assertEquals(10, service.findProduct("P-001").orElseThrow().qtyReserved(), "nothing reserved");
        assertTrue(service.findDeliveryOrder("DO-001").isEmpty());
    }

    @Test
    @DisplayName("TC-INV-14 process back-orders after receiving stock")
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
    @DisplayName("TC-INV-15 adjust stock with reason")
    void adjustStock() {
        StockMovement stockAdjustmentLog = service.adjustStock("P-001", 150, "Initial miscount of products");
        Optional<Product> product = service.findProduct("P-001");
        assertTrue(product.isPresent());
        assertEquals(150, product.get().qtyOnHand());
        assertNotEquals("N/A", stockAdjustmentLog.reason());
    }

    @Test
    @DisplayName("TC-INV-16 process back-orders after adjusting stock")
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
    @DisplayName("TC-INV-17 product helper methods")
    void productHelpers() {
        Product p = new Product("X", "X", "X", "C", "pcs", 10, 7, 4, 20);
        assertEquals(3, p.available());
        assertTrue(p.isLowStock());
        assertThrows(IllegalArgumentException.class, () -> new Product("X", "X", "X", "C", "pcs", 1, 2, 0, 0));
    }
}
