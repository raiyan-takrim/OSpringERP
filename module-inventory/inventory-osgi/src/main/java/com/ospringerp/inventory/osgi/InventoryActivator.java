package com.ospringerp.inventory.osgi;

import com.ospringerp.inventory.api.Category;
import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.inventory.api.Product;
import com.ospringerp.inventory.api.UnitOfMeasurement;
import com.ospringerp.inventory.core.repository.*;
import com.ospringerp.inventory.core.seed.InventorySeedData;
import com.ospringerp.inventory.core.service.InventoryServiceImpl;
import java.util.Dictionary;
import java.util.Hashtable;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

/**
 * OSGi wiring for Inventory: builds the same core objects as InventoryConfig does in Spring,
 * then publishes InventoryService in the OSGi service registry and adds the Gogo commands
 * {@code inventory:products}, {@code inventory:lowstock}, {@code inventory:reserve <id> <qty>}.
 */
public class InventoryActivator implements BundleActivator {

    private ServiceRegistration<InventoryService> serviceRegistration;
    private ServiceRegistration<?> commandsRegistration;

    @Override
    public void start(BundleContext context) {
        Repository<Product> productRepository = new InMemoryProductRepository();
        Repository<Category> categoryRepository = new InMemoryCategoryRepository();
        Repository<UnitOfMeasurement> measurementRepository = new InMemoryMeasurementRepository();
        InventorySeedData.load(productRepository, categoryRepository, measurementRepository);
        InventoryService service = new InventoryServiceImpl(productRepository, categoryRepository, measurementRepository, new InMemoryDeliveryOrderRepository(), new InMemoryStockMovementRepository());

        Dictionary<String, Object> props = new Hashtable<>();
        props.put("module", "inventory");
        serviceRegistration = context.registerService(InventoryService.class, service, props);

        Dictionary<String, Object> cmdProps = new Hashtable<>();
        cmdProps.put("osgi.command.scope", "inventory");
        cmdProps.put("osgi.command.function", new String[] {"products", "productAdd", "productUpdate", "categories", "categoryAdd", "categoryUpdate", "measurements", "measurementAdd", "measurementUpdate", "stockMovements", "deliveryOrders", "adjustStock", "lowstock", "reserve"});
        commandsRegistration = context.registerService(Object.class, new InventoryCommands(service), cmdProps);

        System.out.println("[inventory] InventoryService registered");
    }

    @Override
    public void stop(BundleContext context) {
        if (commandsRegistration != null) {
            commandsRegistration.unregister();
        }
        if (serviceRegistration != null) {
            serviceRegistration.unregister();
        }
        System.out.println("[inventory] InventoryService unregistered");
    }
}
