package com.ospringerp.sales.spring;

import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.sales.api.SalesService;
import com.ospringerp.sales.core.repository.CustomerRepository;
import com.ospringerp.sales.core.repository.InMemoryCustomerRepository;
import com.ospringerp.sales.core.repository.InMemorySalesOrderRepository;
import com.ospringerp.sales.core.repository.InMemorySalesReturnRepository;
import com.ospringerp.sales.core.repository.SalesOrderRepository;
import com.ospringerp.sales.core.repository.SalesReturnRepository;
import com.ospringerp.sales.core.seed.SalesSeedData;
import com.ospringerp.sales.core.service.SalesServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring wiring for Sales. {@link InventoryService} and {@link InvoicingService} are injected BY TYPE:
 * Spring finds the beans declared by those modules. This module never sees their -core.
 * Every bean name begins with {@code sales} per {@code BeanNamingConventionTest}.
 */
@Configuration
public class SalesConfig {

    @Bean
    public SalesOrderRepository salesOrderRepository() {
        SalesOrderRepository repository = new InMemorySalesOrderRepository();
        SalesSeedData.loadOrders(repository);
        return repository;
    }

    @Bean
    public CustomerRepository salesCustomerRepository() {
        CustomerRepository repository = new InMemoryCustomerRepository();
        SalesSeedData.loadCustomers(repository);
        return repository;
    }

    @Bean
    public SalesReturnRepository salesReturnRepository() {
        return new InMemorySalesReturnRepository();
    }

    @Bean
    public SalesService salesService(SalesOrderRepository salesOrderRepository,
                                     CustomerRepository salesCustomerRepository,
                                     SalesReturnRepository salesReturnRepository,
                                     InventoryService inventoryService,
                                     InvoicingService invoicingService) {
        return new SalesServiceImpl(salesOrderRepository, salesCustomerRepository, salesReturnRepository,
                inventoryService, invoicingService);
    }
}
