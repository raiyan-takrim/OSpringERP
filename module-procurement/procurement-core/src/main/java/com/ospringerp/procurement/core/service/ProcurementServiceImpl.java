package com.ospringerp.procurement.core.service;

import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.procurement.api.ProcurementService;
import com.ospringerp.procurement.api.PurchaseOrder;
import com.ospringerp.procurement.api.SupplierPrice;
import com.ospringerp.procurement.api.Vendor;
import com.ospringerp.procurement.core.repository.PurchaseOrderRepository;
import com.ospringerp.procurement.core.repository.RequisitionRepository;
import com.ospringerp.procurement.core.repository.SupplierPriceRepository;
import com.ospringerp.procurement.core.repository.VendorRepository;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Procurement business logic. Plain Java: dependencies arrive through the constructor.
 * Other modules are used ONLY through their APIs ({@link InventoryService}, {@link InvoicingService}).
 */
public class ProcurementServiceImpl implements ProcurementService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final VendorRepository vendorRepository;
    @SuppressWarnings("unused") // used by the requisition use case
    private final RequisitionRepository requisitionRepository;
    private final SupplierPriceRepository supplierPriceRepository;
    @SuppressWarnings("unused") // used by: receive goods (receiveStock), draft POs for low stock (lowStockProducts)
    private final InventoryService inventoryService;
    @SuppressWarnings("unused") // used by: create vendor bill from purchase order (createVendorBill)
    private final InvoicingService invoicingService;

    public ProcurementServiceImpl(PurchaseOrderRepository purchaseOrderRepository, VendorRepository vendorRepository,
                                  RequisitionRepository requisitionRepository,
                                  SupplierPriceRepository supplierPriceRepository,
                                  InventoryService inventoryService, InvoicingService invoicingService) {
        this.purchaseOrderRepository = Objects.requireNonNull(purchaseOrderRepository, "purchaseOrderRepository");
        this.vendorRepository = Objects.requireNonNull(vendorRepository, "vendorRepository");
        this.requisitionRepository = Objects.requireNonNull(requisitionRepository, "requisitionRepository");
        this.supplierPriceRepository = Objects.requireNonNull(supplierPriceRepository, "supplierPriceRepository");
        this.inventoryService = Objects.requireNonNull(inventoryService, "inventoryService");
        this.invoicingService = Objects.requireNonNull(invoicingService, "invoicingService");
    }

    @Override
    public List<PurchaseOrder> listPurchaseOrders() {
        return purchaseOrderRepository.findAll();
    }

    @Override
    public List<SupplierPrice> listSupplierPrices() {
        return supplierPriceRepository.findAll();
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
