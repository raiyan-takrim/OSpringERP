package com.ospringerp.procurement.core.service;

import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.procurement.api.ProcurementService;
import com.ospringerp.procurement.api.PurchaseOrder;
import com.ospringerp.procurement.api.Vendor;
import com.ospringerp.procurement.core.repository.PurchaseOrderRepository;
import com.ospringerp.procurement.core.repository.VendorRepository;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * PLACEHOLDER - owner replaces. Plain Java: dependencies arrive through the constructor.
 * Other modules are used ONLY through their APIs ({@link InventoryService}, {@link InvoicingService}).
 */
public class ProcurementServiceImpl implements ProcurementService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final VendorRepository vendorRepository;
    /** For the owner's use cases: receive goods (receiveStock), draft POs for low stock (lowStockProducts). */
    @SuppressWarnings("unused")
    private final InventoryService inventoryService;
    /** For the owner's use case: create vendor bill from purchase order (createVendorBill). */
    @SuppressWarnings("unused")
    private final InvoicingService invoicingService;

    public ProcurementServiceImpl(PurchaseOrderRepository purchaseOrderRepository, VendorRepository vendorRepository,
                                  InventoryService inventoryService, InvoicingService invoicingService) {
        this.purchaseOrderRepository = Objects.requireNonNull(purchaseOrderRepository, "purchaseOrderRepository");
        this.vendorRepository = Objects.requireNonNull(vendorRepository, "vendorRepository");
        this.inventoryService = Objects.requireNonNull(inventoryService, "inventoryService");
        this.invoicingService = Objects.requireNonNull(invoicingService, "invoicingService");
    }

    @Override
    public List<PurchaseOrder> listPurchaseOrders() {
        return purchaseOrderRepository.findAll();
    }

    @Override
    public List<Vendor> listVendors() {
        return vendorRepository.findAll();
    }

    @Override
    public Optional<Vendor> findVendor(String vendorId) {
        return vendorRepository.findById(vendorId);
    }
}
