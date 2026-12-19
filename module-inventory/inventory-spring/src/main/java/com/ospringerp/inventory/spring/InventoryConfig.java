package com.ospringerp.inventory.spring;

import com.ospringerp.inventory.api.Category;
import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.inventory.api.StockMovement;
import com.ospringerp.inventory.api.UnitOfMeasurement;
import com.ospringerp.inventory.core.repository.*;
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
        return new InMemoryProductRepository();
    }

    @Bean
    public Repository<Category> inventoryCategoryRepository() {
        return new InMemoryCategoryRepository();
    }

    @Bean
    public Repository<UnitOfMeasurement> inventoryMeasurementRepository() {
        return new InMemoryMeasurementRepository();
    }

    @Bean
    public DeliveryOrderRepository inventoryDeliveryOrderRepository() {
        return new InMemoryDeliveryOrderRepository();
    }

    @Bean
    public Repository<StockMovement> inventoryStockMovementRepository() {
        return new InMemoryStockMovementRepository();
    }

    /** Exposed by its API type, so other modules (Sales, Procurement) can inject it. */
    @Bean
    public InventoryService inventoryService(ProductRepository inventoryProductRepository,
                                             Repository<Category> inventoryCategoryRepository,
                                             Repository<UnitOfMeasurement> inventoryMeasurementRepository,
                                             DeliveryOrderRepository inventoryDeliveryOrderRepository,
                                             Repository<StockMovement> inventoryStockMovementRepository) {
        InventorySeedData.load(inventoryProductRepository, inventoryCategoryRepository, inventoryMeasurementRepository);
        return new InventoryServiceImpl(inventoryProductRepository, inventoryCategoryRepository, inventoryMeasurementRepository, inventoryDeliveryOrderRepository, inventoryStockMovementRepository);
    }
}
