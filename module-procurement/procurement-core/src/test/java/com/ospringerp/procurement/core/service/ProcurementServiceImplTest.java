package com.ospringerp.procurement.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;

import com.ospringerp.common.Money;
import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.inventory.api.Product;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.procurement.api.PurchaseOrder;
import com.ospringerp.procurement.api.PurchaseOrderItem;
import com.ospringerp.procurement.api.PurchaseOrderStatus;
import com.ospringerp.procurement.core.repository.InMemoryPurchaseOrderRepository;
import com.ospringerp.procurement.core.repository.InMemoryRequisitionRepository;
import com.ospringerp.procurement.core.repository.InMemorySupplierPriceRepository;
import com.ospringerp.procurement.core.repository.InMemoryVendorRepository;
import com.ospringerp.procurement.core.seed.ProcurementSeedData;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Procurement unit tests. Inventory and Invoicing are Mockito mocks of their APIs. */
@ExtendWith(MockitoExtension.class)
class ProcurementServiceImplTest {

    @Mock
    private InventoryService inventoryService;
    @Mock
    private InvoicingService invoicingService;

    /** "Today" in every test. */
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 14);

    private ProcurementServiceImpl service;

    @BeforeEach
    void setUp() {
        InMemoryPurchaseOrderRepository purchaseOrders = new InMemoryPurchaseOrderRepository();
        InMemoryVendorRepository vendors = new InMemoryVendorRepository();
        InMemoryRequisitionRepository requisitions = new InMemoryRequisitionRepository();
        InMemorySupplierPriceRepository supplierPrices = new InMemorySupplierPriceRepository();
        ProcurementSeedData.load(purchaseOrders, vendors, requisitions, supplierPrices);
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new ProcurementServiceImpl(purchaseOrders, vendors, requisitions, supplierPrices,
                inventoryService, invoicingService, clock);

    }

    @Test
    @DisplayName("TC-PRO-01 list returns all seed purchase orders ordered by id; totals come from the lines")
    void listReturnsSeedData() {
        assertEquals(6, service.listPurchaseOrders().size());
        assertEquals("PO-001", service.listPurchaseOrders().get(0).id());
        assertEquals(Money.of("4800.00"), service.listPurchaseOrders().get(0).total());
        assertEquals(Money.of("1350.00"), service.listPurchaseOrders().get(1).total());
    }

    @Test
    @DisplayName("TC-PRO-02 vendors are owned by Procurement; every seed PO and price refers to an existing vendor")
    void vendors() {
        assertEquals("Timber Supply Sdn Bhd", service.findVendor("V-001").orElseThrow().name());
        assertTrue(service.findVendor("V-999").isEmpty());
        assertTrue(service.listPurchaseOrders().stream()
                .allMatch(po -> service.findVendor(po.vendorId()).isPresent()));
        assertTrue(service.listSupplierPrices().stream()
                .allMatch(price -> service.findVendor(price.vendorId()).isPresent()));
    }

    // ---------- UC1 Manage purchase orders ----------

    /** Inventory products as InventoryService would return them (same as InventorySeedData). */
    private void stubProducts() {
        lenient().when(inventoryService.findProduct("P-001")).thenReturn(Optional.of(
                new Product("P-001", "RM-OAK-2M", "Oak Plank 2m", "Raw Material", "pcs", 120, 10, 40, 200)));
        lenient().when(inventoryService.findProduct("P-002")).thenReturn(Optional.of(
                new Product("P-002", "RM-BRK-STL", "Steel Bracket", "Raw Material", "pcs", 30, 0, 50, 300)));
        lenient().when(inventoryService.findProduct("P-003")).thenReturn(Optional.of(
                new Product("P-003", "RM-SCR-100", "Wood Screw (box 100)", "Consumable", "box", 45, 5, 20, 80)));
    }

    @Test
    @DisplayName("TC-PRO-03 create PO: DRAFT, dated today, prices from price list, expected = today + longest lead time")
    void createPurchaseOrder() {
        stubProducts();
        PurchaseOrder po = service.createPurchaseOrder("V-001",
                List.of(new PurchaseOrderItem("P-001", 10), new PurchaseOrderItem("P-003", 4)));

        assertEquals("PO-007", po.id());
        assertEquals(PurchaseOrderStatus.DRAFT, po.status());
        assertEquals(TODAY, po.orderDate());
        assertEquals(TODAY.plusDays(7), po.expectedDate());
        assertEquals("Oak Plank 2m", po.lines().get(0).productName());
        assertEquals(Money.of("352.00"), po.total()); // 10 x 30.00 + 4 x 13.00
        assertEquals(po, service.findPurchaseOrder("PO-007").orElseThrow());
    }

    @Test
    @DisplayName("TC-PRO-04 create PO rejects unknown vendor/product, no items, duplicates, product not supplied, qty <= 0")
    void createPurchaseOrderInvalid() {
        stubProducts();
        List<PurchaseOrderItem> oneItem = List.of(new PurchaseOrderItem("P-001", 1));
        assertThrows(IllegalArgumentException.class, () -> service.createPurchaseOrder("V-999", oneItem));
        assertThrows(IllegalArgumentException.class, () -> service.createPurchaseOrder("V-001", List.of()));
        assertThrows(IllegalArgumentException.class, () -> service.createPurchaseOrder("V-001",
                List.of(new PurchaseOrderItem("P-001", 1), new PurchaseOrderItem("P-001", 2))));
        assertThrows(IllegalArgumentException.class,
                () -> service.createPurchaseOrder("V-001", List.of(new PurchaseOrderItem("P-002", 1))));
        assertThrows(IllegalArgumentException.class,
                () -> service.createPurchaseOrder("V-001", List.of(new PurchaseOrderItem("P-999", 1))));
        assertThrows(IllegalArgumentException.class, () -> new PurchaseOrderItem("P-001", 0));
        assertEquals(6, service.listPurchaseOrders().size(), "nothing was saved");
    }

    @Test
    @DisplayName("TC-PRO-05 view PO: known id found, unknown id empty")
    void findPurchaseOrder() {
        assertEquals(Money.of("5000.00"), service.findPurchaseOrder("PO-005").orElseThrow().total());
        assertTrue(service.findPurchaseOrder("PO-999").isEmpty());
    }

    @Test
    @DisplayName("TC-PRO-06 edit draft PO: change quantity, add a product, remove a line")
    void editDraftPurchaseOrder() {
        stubProducts();
        PurchaseOrder changed = service.setLineQuantity("PO-002", "P-002", 300);
        assertEquals(Money.of("1500.00"), changed.total());

        PurchaseOrder added = service.setLineQuantity("PO-002", "P-003", 10);
        assertEquals(2, added.lines().size());
        assertEquals(Money.of("1625.00"), added.total()); // 1500 + 10 x 12.50

        PurchaseOrder removed = service.setLineQuantity("PO-002", "P-002", 0);
        assertEquals(1, removed.lines().size());
        assertEquals("P-003", removed.lines().get(0).productId());
        assertEquals(removed.orderDate().plusDays(3), removed.expectedDate(), "lead time recalculated");
    }

    @Test
    @DisplayName("TC-PRO-07 edit rejects non-draft PO, removing the last line, negative qty, product not supplied")
    void editPurchaseOrderInvalid() {
        stubProducts();
        assertThrows(IllegalStateException.class, () -> service.setLineQuantity("PO-005", "P-004", 5));
        assertThrows(IllegalArgumentException.class, () -> service.setLineQuantity("PO-002", "P-002", 0));
        assertThrows(IllegalArgumentException.class, () -> service.setLineQuantity("PO-002", "P-002", -1));
        assertThrows(IllegalArgumentException.class, () -> service.setLineQuantity("PO-002", "P-001", 5));
        assertThrows(IllegalArgumentException.class, () -> service.setLineQuantity("PO-999", "P-002", 5));
        assertEquals(Money.of("1350.00"), service.findPurchaseOrder("PO-002").orElseThrow().total(), "unchanged");
    }

    @Test
    @DisplayName("TC-PRO-08 delete: draft PO is removed; non-draft and unknown PO are rejected")
    void deletePurchaseOrder() {
        service.deletePurchaseOrder("PO-002");
        assertTrue(service.findPurchaseOrder("PO-002").isEmpty());

        assertThrows(IllegalStateException.class, () -> service.deletePurchaseOrder("PO-005"));
        assertThrows(IllegalArgumentException.class, () -> service.deletePurchaseOrder("PO-999"));
        assertTrue(service.findPurchaseOrder("PO-005").isPresent());
    }

    @Test
    @DisplayName("TC-PRO-09 cancel: DRAFT/CONFIRMED become CANCELLED; received, billed or cancelled POs are rejected")
    void cancelPurchaseOrder() {
        assertEquals(PurchaseOrderStatus.CANCELLED, service.cancelPurchaseOrder("PO-005").status());
        assertEquals(PurchaseOrderStatus.CANCELLED, service.cancelPurchaseOrder("PO-002").status());

        assertThrows(IllegalStateException.class, () -> service.cancelPurchaseOrder("PO-005")); // already cancelled
        assertThrows(IllegalStateException.class, () -> service.cancelPurchaseOrder("PO-003")); // RECEIVED
        assertThrows(IllegalStateException.class, () -> service.cancelPurchaseOrder("PO-001")); // BILLED
    }
}
