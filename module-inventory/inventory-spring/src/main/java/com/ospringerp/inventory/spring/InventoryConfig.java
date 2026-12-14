package com.ospringerp.inventory.spring;

import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.inventory.core.repository.DeliveryOrderRepository;
import com.ospringerp.inventory.core.repository.InMemoryDeliveryOrderRepository;
import com.ospringerp.inventory.core.repository.InMemoryProductRepository;
import com.ospringerp.inventory.core.repository.ProductRepository;
import com.ospringerp.inventory.core.seed.InventorySeedData;
import com.ospringerp.inventory.core.service.InventoryServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring wiring for Inventory. The core classes have no annotations; Spring creates them here
 * and injects dependencies through their constructors (dependency injection by type).
 */
@Configuration
public class InventoryConfig {

    @Bean
    public ProductRepository inventoryProductRepository() {
        ProductRepository repository = new InMemoryProductRepository();
        InventorySeedData.load(repository);
        return repository;
    }

    @Bean
    public DeliveryOrderRepository inventoryDeliveryOrderRepository() {
        return new InMemoryDeliveryOrderRepository();
    }

    /** Exposed by its API type, so other modules (Sales, Procurement) can inject it. */
    @Bean
    public InventoryService inventoryService(ProductRepository inventoryProductRepository,
                                             DeliveryOrderRepository inventoryDeliveryOrderRepository) {
        return new InventoryServiceImpl(inventoryProductRepository, inventoryDeliveryOrderRepository);
    }
}
