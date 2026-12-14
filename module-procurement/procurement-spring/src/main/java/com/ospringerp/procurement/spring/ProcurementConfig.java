package com.ospringerp.procurement.spring;

import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.procurement.api.ProcurementService;
import com.ospringerp.procurement.core.repository.InMemoryPurchaseOrderRepository;
import com.ospringerp.procurement.core.repository.InMemoryVendorRepository;
import com.ospringerp.procurement.core.repository.VendorRepository;
import com.ospringerp.procurement.core.repository.PurchaseOrderRepository;
import com.ospringerp.procurement.core.seed.ProcurementSeedData;
import com.ospringerp.procurement.core.service.ProcurementServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Spring wiring for Procurement (PLACEHOLDER - owner replaces). */
@Configuration
public class ProcurementConfig {

    @Bean
    public PurchaseOrderRepository procurementPurchaseOrderRepository() {
        PurchaseOrderRepository repository = new InMemoryPurchaseOrderRepository();
        ProcurementSeedData.loadPurchaseOrders(repository);
        return repository;
    }

    @Bean
    public VendorRepository procurementVendorRepository() {
        VendorRepository repository = new InMemoryVendorRepository();
        ProcurementSeedData.loadVendors(repository);
        return repository;
    }

    @Bean
    public ProcurementService procurementService(PurchaseOrderRepository procurementPurchaseOrderRepository,
                                                 VendorRepository procurementVendorRepository,
                                                 InventoryService inventoryService,
                                                 InvoicingService invoicingService) {
        return new ProcurementServiceImpl(procurementPurchaseOrderRepository, procurementVendorRepository,
                inventoryService, invoicingService);
    }
}
