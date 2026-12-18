package com.ospringerp.procurement.core.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ospringerp.common.Money;
import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.inventory.api.Product;
import com.ospringerp.inventory.api.ProductNotFoundException;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.invoicing.api.InvoiceStatus;
import com.ospringerp.invoicing.api.InvoiceType;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.procurement.api.LowStockReorderResult;
import com.ospringerp.procurement.api.PurchaseOrder;
import com.ospringerp.procurement.api.PurchaseOrderItem;
import com.ospringerp.procurement.api.PurchaseOrderStatus;
import com.ospringerp.procurement.api.PurchaseRequisition;
import com.ospringerp.procurement.api.RequisitionStatus;
import com.ospringerp.procurement.api.VendorRating;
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
    private InMemoryPurchaseOrderRepository purchaseOrders;
    private InMemoryVendorRepository vendors;
    private InMemoryRequisitionRepository requisitions;
    private InMemorySupplierPriceRepository supplierPrices;

    @BeforeEach
    void setUp() {
        purchaseOrders = new InMemoryPurchaseOrderRepository();
        vendors = new InMemoryVendorRepository();
        requisitions = new InMemoryRequisitionRepository();
        supplierPrices = new InMemorySupplierPriceRepository();
        ProcurementSeedData.load(purchaseOrders, vendors, requisitions, supplierPrices);
        service = serviceOn(TODAY);
    }

    /** A service over the same repositories whose "today" is {@code day}. */
    private ProcurementServiceImpl serviceOn(LocalDate day) {
        Clock clock = Clock.fixed(day.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        return new ProcurementServiceImpl(purchaseOrders, vendors, requisitions, supplierPrices,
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

    // ---------- UC2 Confirm purchase order and receive goods ----------

    @Test
    @DisplayName("TC-PRO-10 confirm: DRAFT becomes CONFIRMED, expected date = today + lead time; non-draft PO is rejected")
    void confirmPurchaseOrder() {
        PurchaseOrder po = service.confirmPurchaseOrder("PO-002");
        assertEquals(PurchaseOrderStatus.CONFIRMED, po.status());
        assertEquals(TODAY.plusDays(5), po.expectedDate(), "V-002 delivers P-002 in 5 days");
        assertEquals(LocalDate.of(2026, 11, 20), po.orderDate(), "order date unchanged");
        assertThrows(IllegalStateException.class, () -> service.confirmPurchaseOrder("PO-002"));
        assertThrows(IllegalStateException.class, () -> service.confirmPurchaseOrder("PO-003"));
        assertThrows(IllegalArgumentException.class, () -> service.confirmPurchaseOrder("PO-999"));
    }

    @Test
    @DisplayName("TC-PRO-11 partial receipt: stock added via Inventory, PO becomes PARTIALLY_RECEIVED")
    void receivePartially() {
        PurchaseOrder po = service.receiveGoods("PO-005", "P-004", 8);

        verify(inventoryService).receiveStock("P-004", 8, "PO-005");
        assertEquals(PurchaseOrderStatus.PARTIALLY_RECEIVED, po.status());
        assertEquals(8, po.lines().get(0).qtyReceived());
        assertNull(po.receivedDate());
    }

    @Test
    @DisplayName("TC-PRO-12 complete receipt: PO becomes RECEIVED with today's date (on time before expected date)")
    void receiveCompletely() {
        service.receiveGoods("PO-005", "P-004", 8);
        PurchaseOrder po = service.receiveGoods("PO-005", "P-004", 12);

        verify(inventoryService).receiveStock("P-004", 12, "PO-005");
        assertEquals(PurchaseOrderStatus.RECEIVED, po.status());
        assertEquals(TODAY, po.receivedDate());
        assertTrue(po.isOnTime(), "expected 2026-12-16, received 2026-12-14");
    }

    @Test
    @DisplayName("TC-PRO-13 receive all: every remaining line is received in one step")
    void receiveAll() {
        stubProducts();
        PurchaseOrder created = service.createPurchaseOrder("V-002",
                List.of(new PurchaseOrderItem("P-002", 100), new PurchaseOrderItem("P-003", 5)));
        service.confirmPurchaseOrder(created.id());
        service.receiveGoods(created.id(), "P-002", 40);

        PurchaseOrder po = service.receiveAllGoods(created.id());

        verify(inventoryService).receiveStock("P-002", 60, created.id());
        verify(inventoryService).receiveStock("P-003", 5, created.id());
        assertEquals(PurchaseOrderStatus.RECEIVED, po.status());
        assertTrue(po.isFullyReceived());
    }

    @Test
    @DisplayName("TC-PRO-14 receive rejects DRAFT/RECEIVED PO, product not on PO, qty <= 0 or above remaining")
    void receiveInvalid() {
        assertThrows(IllegalStateException.class, () -> service.receiveGoods("PO-002", "P-002", 10)); // DRAFT
        assertThrows(IllegalStateException.class, () -> service.receiveGoods("PO-003", "P-001", 1));  // RECEIVED
        assertThrows(IllegalArgumentException.class, () -> service.receiveGoods("PO-005", "P-001", 1));
        assertThrows(IllegalArgumentException.class, () -> service.receiveGoods("PO-005", "P-004", 0));
        assertThrows(IllegalArgumentException.class, () -> service.receiveGoods("PO-005", "P-004", 21));
        assertThrows(IllegalArgumentException.class, () -> service.receiveGoods("PO-999", "P-004", 1));

        verify(inventoryService, never()).receiveStock(anyString(), anyInt(), anyString());
        assertEquals(PurchaseOrderStatus.CONFIRMED, service.findPurchaseOrder("PO-005").orElseThrow().status());
    }

    @Test
    @DisplayName("TC-PRO-15 if Inventory refuses the receipt, the purchase order is left unchanged")
    void inventoryFailureLeavesPoUnchanged() {
        when(inventoryService.receiveStock("P-004", 5, "PO-005"))
                .thenThrow(new ProductNotFoundException("P-004"));

        assertThrows(ProductNotFoundException.class, () -> service.receiveGoods("PO-005", "P-004", 5));

        PurchaseOrder po = service.findPurchaseOrder("PO-005").orElseThrow();
        assertEquals(PurchaseOrderStatus.CONFIRMED, po.status());
        assertEquals(0, po.lines().get(0).qtyReceived());
        assertFalse(po.hasReceivedAnything());
        assertDoesNotThrow(() -> service.cancelPurchaseOrder("PO-005"), "still cancellable");
    }

    // ---------- UC3 Create vendor bill from purchase order ----------

    /** A DRAFT vendor bill as InvoicingService would return it. */
    private static Invoice bill(String id, String poId, String vendorId, String vendorName, Money amount) {
        return new Invoice(id, InvoiceType.VENDOR_BILL, poId, vendorId, vendorName, TODAY, TODAY.plusDays(30),
                InvoiceStatus.DRAFT, amount, Money.ZERO);
    }

    @Test
    @DisplayName("TC-PRO-16 bill a RECEIVED PO: Invoicing gets PO id, vendor and PO total; PO becomes BILLED")
    void createVendorBill() {
        Invoice expected = bill("BILL-002", "PO-003", "V-001", "Timber Supply Sdn Bhd", Money.of("3000.00"));
        when(invoicingService.findInvoiceBySource("PO-003")).thenReturn(Optional.empty());
        when(invoicingService.createVendorBill("PO-003", "V-001", "Timber Supply Sdn Bhd", Money.of("3000.00")))
                .thenReturn(expected);

        Invoice bill = service.createVendorBill("PO-003");

        assertEquals("BILL-002", bill.id());
        assertEquals(PurchaseOrderStatus.BILLED, service.findPurchaseOrder("PO-003").orElseThrow().status());
    }

    @Test
    @DisplayName("TC-PRO-17 bill rejects DRAFT, CONFIRMED, already BILLED and unknown POs; Invoicing not called")
    void createVendorBillInvalid() {
        when(invoicingService.findInvoiceBySource(anyString())).thenReturn(Optional.empty());
        when(invoicingService.findInvoiceBySource("PO-001")).thenReturn(Optional.of(
                bill("BILL-001", "PO-001", "V-001", "Timber Supply Sdn Bhd", Money.of("4800.00"))));

        assertThrows(IllegalStateException.class, () -> service.createVendorBill("PO-002")); // DRAFT
        assertThrows(IllegalStateException.class, () -> service.createVendorBill("PO-005")); // CONFIRMED
        IllegalStateException billed = assertThrows(IllegalStateException.class,
                () -> service.createVendorBill("PO-001"));
        assertTrue(billed.getMessage().contains("BILL-001"));
        assertThrows(IllegalArgumentException.class, () -> service.createVendorBill("PO-999"));

        verify(invoicingService, never()).createVendorBill(anyString(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("TC-PRO-18 a PO that Invoicing already has a bill for is not billed twice")
    void noDuplicateBill() {
        when(invoicingService.findInvoiceBySource("PO-004")).thenReturn(Optional.of(
                bill("BILL-009", "PO-004", "V-002", "Besi Kuat Hardware", Money.of("500.00"))));

        assertThrows(IllegalStateException.class, () -> service.createVendorBill("PO-004"));
        verify(invoicingService, never()).createVendorBill(anyString(), anyString(), anyString(), any());
        assertEquals(PurchaseOrderStatus.RECEIVED, service.findPurchaseOrder("PO-004").orElseThrow().status());
    }

    @Test
    @DisplayName("TC-PRO-19 if Invoicing refuses the bill, the PO stays RECEIVED; findVendorBill asks Invoicing")
    void invoicingFailureLeavesPoReceived() {
        when(invoicingService.findInvoiceBySource("PO-006")).thenReturn(Optional.empty());
        when(invoicingService.createVendorBill(anyString(), anyString(), anyString(), any()))
                .thenThrow(new IllegalArgumentException("PO-006 already has a bill"));

        assertThrows(IllegalArgumentException.class, () -> service.createVendorBill("PO-006"));
        assertEquals(PurchaseOrderStatus.RECEIVED, service.findPurchaseOrder("PO-006").orElseThrow().status());
        assertTrue(service.findVendorBill("PO-006").isEmpty());
    }

    // ---------- UC4 Submit and approve purchase requisition ----------

    @Test
    @DisplayName("TC-PRO-20 submit requisition: SUBMITTED, dated today, next PR id")
    void submitRequisition() {
        stubProducts();
        PurchaseRequisition r = service.submitRequisition("P-002", 100, "Aiman (Warehouse)", "Brackets for new racks");

        assertEquals("PR-004", r.id());
        assertEquals(RequisitionStatus.SUBMITTED, r.status());
        assertEquals(TODAY, r.requestDate());
        assertEquals(r, service.findRequisition("PR-004").orElseThrow());
        assertEquals(4, service.listRequisitions().size());
    }

    @Test
    @DisplayName("TC-PRO-21 submit rejects unknown product, qty <= 0, blank requester or reason")
    void submitRequisitionInvalid() {
        stubProducts();
        assertThrows(IllegalArgumentException.class, () -> service.submitRequisition("P-999", 10, "Aiman", "x"));
        assertThrows(IllegalArgumentException.class, () -> service.submitRequisition("P-002", 0, "Aiman", "x"));
        assertThrows(IllegalArgumentException.class, () -> service.submitRequisition("P-002", 10, " ", "x"));
        assertThrows(IllegalArgumentException.class, () -> service.submitRequisition("P-002", 10, "Aiman", ""));
        assertEquals(3, service.listRequisitions().size(), "nothing was saved");
    }

    @Test
    @DisplayName("TC-PRO-22 approve: APPROVED, draft PO from the cheapest vendor, linked both ways")
    void approveRequisition() {
        stubProducts();
        PurchaseRequisition r = service.approveRequisition("PR-001", "Farid (Manager)");

        assertEquals(RequisitionStatus.APPROVED, r.status());
        assertEquals("Farid (Manager)", r.decidedBy());
        PurchaseOrder po = service.findPurchaseOrder(r.purchaseOrderId()).orElseThrow();
        assertEquals(PurchaseOrderStatus.DRAFT, po.status());
        assertEquals("V-002", po.vendorId(), "V-002 sells P-003 at RM 12.50, V-001 at RM 13.00");
        assertEquals(50, po.lines().get(0).qtyOrdered());
        assertEquals(Money.of("625.00"), po.total());
        assertEquals("PR-001", po.requisitionId());
    }

    @Test
    @DisplayName("TC-PRO-23 approve rejects own requisition, already decided, unknown id, blank approver")
    void approveRequisitionInvalid() {
        assertThrows(IllegalArgumentException.class,
                () -> service.approveRequisition("PR-001", "aiman (warehouse)")); // the requester
        assertThrows(IllegalStateException.class, () -> service.approveRequisition("PR-002", "Farid (Manager)"));
        assertThrows(IllegalStateException.class, () -> service.approveRequisition("PR-003", "Farid (Manager)"));
        assertThrows(IllegalArgumentException.class, () -> service.approveRequisition("PR-999", "Farid (Manager)"));
        assertThrows(IllegalArgumentException.class, () -> service.approveRequisition("PR-001", " "));

        assertEquals(RequisitionStatus.SUBMITTED, service.findRequisition("PR-001").orElseThrow().status());
        assertEquals(6, service.listPurchaseOrders().size(), "no PO created");
    }

    @Test
    @DisplayName("TC-PRO-24 approve fails when no vendor supplies the product; requisition stays SUBMITTED")
    void approveWithoutSupplier() {
        when(inventoryService.findProduct("P-006")).thenReturn(Optional.of(
                new Product("P-006", "RM-GLU-1L", "Wood Glue 1L", "Consumable", "btl", 5, 0, 10, 40)));
        PurchaseRequisition r = service.submitRequisition("P-006", 20, "Siti (Production)", "Glue for assembly");

        assertThrows(IllegalStateException.class, () -> service.approveRequisition(r.id(), "Farid (Manager)"));
        assertEquals(RequisitionStatus.SUBMITTED, service.findRequisition(r.id()).orElseThrow().status());
        assertEquals(6, service.listPurchaseOrders().size());
    }

    @Test
    @DisplayName("TC-PRO-25 reject: REJECTED with reason, no PO; own, decided or reason-less rejections refused")
    void rejectRequisition() {
        assertThrows(IllegalArgumentException.class, () -> service.rejectRequisition("PR-001", "Farid", " "));
        assertThrows(IllegalArgumentException.class,
                () -> service.rejectRequisition("PR-001", "Aiman (Warehouse)", "No budget"));

        PurchaseRequisition r = service.rejectRequisition("PR-001", "Farid (Manager)", "No budget this month");

        assertEquals(RequisitionStatus.REJECTED, r.status());
        assertEquals("No budget this month", r.decisionNote());
        assertNull(r.purchaseOrderId());
        assertEquals(6, service.listPurchaseOrders().size());
        assertThrows(IllegalStateException.class, () -> service.rejectRequisition("PR-001", "Farid", "again"));
    }

    @Test
    @DisplayName("TC-PRO-26 a draft PO created from a requisition cannot be deleted, only cancelled")
    void poFromRequisitionCannotBeDeleted() {
        stubProducts();
        String poId = service.approveRequisition("PR-001", "Farid (Manager)").purchaseOrderId();

        assertThrows(IllegalStateException.class, () -> service.deletePurchaseOrder(poId));
        assertEquals(PurchaseOrderStatus.CANCELLED, service.cancelPurchaseOrder(poId).status());
    }

    // ---------- UC5 Generate draft purchase orders for low-stock items ----------

    private static final Product STEEL_BRACKET =
            new Product("P-002", "RM-BRK-STL", "Steel Bracket", "Raw Material", "pcs", 30, 0, 50, 300);
    private static final Product DINING_TABLE =
            new Product("P-005", "FG-TBL-DIN", "Dining Table 6-Seat", "Finished Good", "pcs", 5, 2, 4, 20);
    private static final Product WOOD_SCREW_LOW =
            new Product("P-003", "RM-SCR-100", "Wood Screw (box 100)", "Consumable", "box", 15, 0, 20, 80);

    private void stubLowStock(Product... products) {
        when(inventoryService.lowStockProducts()).thenReturn(List.of(products));
        for (Product p : products) {
            lenient().when(inventoryService.findProduct(p.id())).thenReturn(Optional.of(p));
        }
    }

    @Test
    @DisplayName("TC-PRO-27 low stock (seed): P-005 ordered up to max from V-003; P-002 skipped (open PO-002)")
    void generateForSeedLowStock() {
        stubLowStock(STEEL_BRACKET, DINING_TABLE);

        LowStockReorderResult result = service.generateLowStockPurchaseOrders();

        assertEquals(1, result.createdOrders().size());
        PurchaseOrder po = result.createdOrders().get(0);
        assertEquals("PO-007", po.id());
        assertEquals("V-003", po.vendorId());
        assertEquals(PurchaseOrderStatus.DRAFT, po.status());
        assertEquals(17, po.lines().get(0).qtyOrdered(), "max 20 - available 3");
        assertEquals(Money.of("18700.00"), po.total());
        assertEquals(TODAY.plusDays(14), po.expectedDate());
        assertEquals(1, result.skippedProducts().size());
        assertTrue(result.skippedProducts().get(0).contains("PO-002"));
    }

    @Test
    @DisplayName("TC-PRO-28 products of the same vendor share one PO; each goes to its cheapest vendor")
    void groupsByVendor() {
        service.cancelPurchaseOrder("PO-002"); // P-002 no longer on an open PO
        stubLowStock(STEEL_BRACKET, WOOD_SCREW_LOW, DINING_TABLE);

        LowStockReorderResult result = service.generateLowStockPurchaseOrders();

        assertEquals(2, result.createdOrders().size());
        PurchaseOrder v002 = result.createdOrders().get(0);
        assertEquals("V-002", v002.vendorId(), "cheapest for P-002 and P-003 (RM 12.50 < RM 13.00)");
        assertEquals(2, v002.lines().size());
        assertEquals(270, v002.lines().get(0).qtyOrdered());
        assertEquals(65, v002.lines().get(1).qtyOrdered(), "max 80 - available 15");
        assertEquals("V-003", result.createdOrders().get(1).vendorId());
        assertTrue(result.skippedProducts().isEmpty());
    }

    @Test
    @DisplayName("TC-PRO-29 running it twice never orders twice: the new POs are open, so all are skipped")
    void idempotent() {
        stubLowStock(STEEL_BRACKET, DINING_TABLE);
        service.generateLowStockPurchaseOrders();

        LowStockReorderResult second = service.generateLowStockPurchaseOrders();

        assertTrue(second.createdOrders().isEmpty());
        assertEquals(2, second.skippedProducts().size());
        assertEquals(7, service.listPurchaseOrders().size());
    }

    @Test
    @DisplayName("TC-PRO-30 a low-stock product no vendor supplies is skipped with a reason")
    void skipsProductWithoutSupplier() {
        stubLowStock(new Product("P-006", "RM-GLU-1L", "Wood Glue 1L", "Consumable", "btl", 5, 0, 10, 40));

        LowStockReorderResult result = service.generateLowStockPurchaseOrders();

        assertTrue(result.createdOrders().isEmpty());
        assertTrue(result.skippedProducts().get(0).contains("no vendor supplies it"));
        assertEquals(6, service.listPurchaseOrders().size());
    }

    @Test
    @DisplayName("TC-PRO-31 nothing low on stock: no purchase orders, nothing skipped")
    void nothingLow() {
        when(inventoryService.lowStockProducts()).thenReturn(List.of());

        LowStockReorderResult result = service.generateLowStockPurchaseOrders();

        assertTrue(result.createdOrders().isEmpty());
        assertTrue(result.skippedProducts().isEmpty());
    }

    // ---------- UC6 Rate vendor performance by on-time delivery ----------

    @Test
    @DisplayName("TC-PRO-32 seed ratings: V-001 2/2 on time (A), V-002 1/2 and 2.0 days late on average (C), V-003 not rated")
    void seedRatings() {
        List<VendorRating> ratings = service.rateVendors();

        assertEquals(3, ratings.size());
        VendorRating v001 = ratings.get(0);
        assertEquals(2, v001.receivedOrders());
        assertEquals(100, v001.onTimePercent());
        assertEquals("A - Excellent", v001.grade());

        VendorRating v002 = ratings.get(1);
        assertEquals(1, v002.onTimeOrders());
        assertEquals(50, v002.onTimePercent());
        assertEquals(2.0, v002.averageDaysLate(), 0.001, "PO-004 4 days late, PO-006 on time");
        assertEquals("C - Fair", v002.grade());

        assertEquals("Not rated", ratings.get(2).grade());
        assertEquals(0, ratings.get(2).receivedOrders());
    }

    @Test
    @DisplayName("TC-PRO-33 receiving on time improves the rating: V-003 becomes A after PO-005 arrives early")
    void ratingUpdatesAfterReceipt() {
        service.receiveAllGoods("PO-005"); // expected 2026-12-16, received 2026-12-14

        VendorRating v003 = service.rateVendor("V-003");
        assertEquals(1, v003.receivedOrders());
        assertEquals(1, v003.onTimeOrders());
        assertEquals("A - Excellent", v003.grade());
    }

    @Test
    @DisplayName("TC-PRO-34 late delivery: overdue open PO counted; receiving it late lowers the rating")
    void lateDelivery() {
        ProcurementServiceImpl fourDaysAfterDue = serviceOn(LocalDate.of(2026, 12, 20)); // PO-005 due 12-16
        assertEquals(1, fourDaysAfterDue.rateVendor("V-003").overdueOpenOrders());

        fourDaysAfterDue.receiveAllGoods("PO-005");

        VendorRating v003 = fourDaysAfterDue.rateVendor("V-003");
        assertEquals(0, v003.overdueOpenOrders());
        assertEquals(0, v003.onTimeOrders());
        assertEquals(4.0, v003.averageDaysLate(), 0.001);
        assertEquals("D - Poor", v003.grade());
    }

    @Test
    @DisplayName("TC-PRO-35 grade boundaries (90/75/50%) and unknown vendor")
    void gradeBoundaries() {
        assertEquals("A - Excellent", ProcurementServiceImpl.grade(10, 9));
        assertEquals("B - Good", ProcurementServiceImpl.grade(10, 8));
        assertEquals("B - Good", ProcurementServiceImpl.grade(4, 3));
        assertEquals("C - Fair", ProcurementServiceImpl.grade(2, 1));
        assertEquals("D - Poor", ProcurementServiceImpl.grade(3, 1));
        assertEquals("Not rated", ProcurementServiceImpl.grade(0, 0));
        assertThrows(IllegalArgumentException.class, () -> service.rateVendor("V-999"));
    }
}
