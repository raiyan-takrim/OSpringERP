package com.ospringerp.procurement.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ospringerp.common.Money;
import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.procurement.core.repository.InMemoryPurchaseOrderRepository;
import com.ospringerp.procurement.core.repository.InMemoryRequisitionRepository;
import com.ospringerp.procurement.core.repository.InMemorySupplierPriceRepository;
import com.ospringerp.procurement.core.repository.InMemoryVendorRepository;
import com.ospringerp.procurement.core.seed.ProcurementSeedData;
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

    private ProcurementServiceImpl service;

    @BeforeEach
    void setUp() {
        InMemoryPurchaseOrderRepository purchaseOrders = new InMemoryPurchaseOrderRepository();
        InMemoryVendorRepository vendors = new InMemoryVendorRepository();
        InMemoryRequisitionRepository requisitions = new InMemoryRequisitionRepository();
        InMemorySupplierPriceRepository supplierPrices = new InMemorySupplierPriceRepository();
        ProcurementSeedData.load(purchaseOrders, vendors, requisitions, supplierPrices);
        service = new ProcurementServiceImpl(purchaseOrders, vendors, requisitions, supplierPrices,
                inventoryService, invoicingService);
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
}
