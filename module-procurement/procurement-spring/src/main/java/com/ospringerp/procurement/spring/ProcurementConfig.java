package com.ospringerp.procurement.spring;

import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.procurement.api.ProcurementService;
import com.ospringerp.procurement.core.repository.InMemoryPurchaseOrderRepository;
import com.ospringerp.procurement.core.repository.InMemoryRequisitionRepository;
import com.ospringerp.procurement.core.repository.InMemorySupplierPriceRepository;
import com.ospringerp.procurement.core.repository.InMemoryVendorRepository;
import com.ospringerp.procurement.core.repository.PurchaseOrderRepository;
import com.ospringerp.procurement.core.repository.RequisitionRepository;
import com.ospringerp.procurement.core.repository.SupplierPriceRepository;
import com.ospringerp.procurement.core.repository.VendorRepository;
import com.ospringerp.procurement.core.seed.ProcurementSeedData;
import com.ospringerp.procurement.core.service.ProcurementServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Spring wiring for Procurement. Every bean name starts with "procurement" (BeanNamingConventionTest). */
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
    public RequisitionRepository procurementRequisitionRepository() {
        RequisitionRepository repository = new InMemoryRequisitionRepository();
        ProcurementSeedData.loadRequisitions(repository);
        return repository;
    }

    @Bean
    public SupplierPriceRepository procurementSupplierPriceRepository() {
        SupplierPriceRepository repository = new InMemorySupplierPriceRepository();
        ProcurementSeedData.loadSupplierPrices(repository);
        return repository;
    }

    @Bean
    public ProcurementService procurementService(PurchaseOrderRepository procurementPurchaseOrderRepository,
                                                 VendorRepository procurementVendorRepository,
                                                 RequisitionRepository procurementRequisitionRepository,
                                                 SupplierPriceRepository procurementSupplierPriceRepository,
                                                 InventoryService inventoryService,
                                                 InvoicingService invoicingService) {
        return new ProcurementServiceImpl(procurementPurchaseOrderRepository, procurementVendorRepository,
                procurementRequisitionRepository, procurementSupplierPriceRepository,
                inventoryService, invoicingService);
    }
}
