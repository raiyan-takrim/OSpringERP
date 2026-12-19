package com.ospringerp.inventory.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ospringerp.inventory.api.DeliveryLine;
import com.ospringerp.inventory.api.DeliveryOrder;
import com.ospringerp.inventory.api.DeliveryStatus;
import com.ospringerp.inventory.api.InsufficientStockException;
import com.ospringerp.inventory.api.Product;
import com.ospringerp.inventory.api.ProductNotFoundException;
import com.ospringerp.inventory.core.repository.*;
import com.ospringerp.inventory.core.seed.InventorySeedData;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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
    @DisplayName("TC-INV-02 low-stock alert lists only products with available < min")
    void lowStock() {
        List<String> ids = service.lowStockProducts().stream().map(Product::id).toList();
        assertEquals(List.of("P-002", "P-005"), ids);
        assertTrue(service.lowStockProducts().stream().allMatch(Product::isLowStock));
    }

    @Test
    @DisplayName("TC-INV-03 reserve stock reduces available quantity")
    void reserveStock() {
        Product after = service.reserveStock("P-001", 5);
        assertEquals(15, after.qtyReserved());
        assertEquals(105, after.available());
        assertEquals(105, service.findProduct("P-001").orElseThrow().available());
    }

    @Test
    @DisplayName("TC-INV-04 reserve rejects quantity greater than available")
    void reserveInsufficient() {
        InsufficientStockException e =
                assertThrows(InsufficientStockException.class, () -> service.reserveStock("P-005", 4));
        assertEquals(3, e.available());
        assertEquals(2, service.findProduct("P-005").orElseThrow().qtyReserved(), "stock must be unchanged");
    }

    @ParameterizedTest(name = "qty = {0}")
    @ValueSource(ints = {0, -1})
    @DisplayName("TC-INV-05 reserve rejects quantity <= 0")
    void reserveRejectsNonPositive(int qty) {
        assertThrows(IllegalArgumentException.class, () -> service.reserveStock("P-001", qty));
    }

    @Test
    @DisplayName("TC-INV-06 reserve rejects unknown product")
    void reserveUnknownProduct() {
        assertThrows(ProductNotFoundException.class, () -> service.reserveStock("P-999", 1));
        assertFalse(service.findProduct("P-999").isPresent());
    }

    @Test
    @DisplayName("TC-INV-08 receive stock increases on hand and can clear a low-stock alert")
    void receiveStock() {
        Product after = service.receiveStock("P-005", 10, "PO-001");
        assertEquals(15, after.qtyOnHand());
        assertEquals(13, after.available());
        assertFalse(after.isLowStock());
        assertThrows(IllegalArgumentException.class, () -> service.receiveStock("P-005", 0, "PO-001"));
        assertThrows(ProductNotFoundException.class, () -> service.receiveStock("P-999", 1, "PO-001"));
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
    @DisplayName("TC-INV-07 product helper methods")
    void productHelpers() {
        Product p = new Product("X", "X", "X", "C", "pcs", 10, 7, 4, 20);
        assertEquals(3, p.available());
        assertTrue(p.isLowStock());
        assertThrows(IllegalArgumentException.class, () -> new Product("X", "X", "X", "C", "pcs", 1, 2, 0, 0));
    }
}
