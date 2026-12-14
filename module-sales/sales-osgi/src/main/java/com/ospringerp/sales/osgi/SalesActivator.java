package com.ospringerp.sales.osgi;

import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.osgi.support.RequiredServices;
import com.ospringerp.sales.api.SalesService;
import com.ospringerp.sales.core.repository.CustomerRepository;
import com.ospringerp.sales.core.repository.InMemoryCustomerRepository;
import com.ospringerp.sales.core.repository.InMemorySalesOrderRepository;
import com.ospringerp.sales.core.repository.SalesOrderRepository;
import com.ospringerp.sales.core.seed.SalesSeedData;
import com.ospringerp.sales.core.service.SalesServiceImpl;
import java.util.Dictionary;
import java.util.Hashtable;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

/**
 * OSGi wiring for Sales, demonstrating DYNAMIC service discovery:
 * <ul>
 *   <li>{@link RequiredServices} (one ServiceTracker per interface) watches the registry for
 *       every service Sales needs;</li>
 *   <li>when they are ALL available, SalesService and the {@code sales:*} commands are registered;</li>
 *   <li>when ANY of them goes away (e.g. {@code stop <inventory id>}), they are unregistered again.</li>
 * </ul>
 * Sales never sees another module's implementation: it only imports their {@code .api} packages.
start}.
#start}.
 */
public class SalesActivator implements BundleActivator, RequiredServices.Lifecycle {

    private BundleContext context;
    private SalesOrderRepository repository;
    private CustomerRepository customerRepository;
    private RequiredServices required;

    private ServiceRegistration<SalesService> serviceRegistration;
    private ServiceRegistration<?> commandsRegistration;

    // ---- BundleActivator: called by the framework when this bundle starts / stops ----

    @Override
    public void start(BundleContext context) {
        this.context = context;
        // Orders and customers live as long as the Sales bundle, so they survive Inventory restarts.
        repository = new InMemorySalesOrderRepository();
        customerRepository = new InMemoryCustomerRepository();
        SalesSeedData.load(repository, customerRepository);

        required = new RequiredServices(context, "sales", this,
                InventoryService.class, InvoicingService.class);
        required.open();
    }

    @Override
    public void stop(BundleContext context) {
        required.close();
    }

    // ---- RequiredServices.Lifecycle: called when the required services appear / disappear ----

    @Override
    public void start(RequiredServices.Services services) {
        SalesService service = new SalesServiceImpl(repository, customerRepository, services.get(InventoryService.class),
                services.get(InvoicingService.class));

        Dictionary<String, Object> props = new Hashtable<>();
        props.put("module", "sales");
        serviceRegistration = context.registerService(SalesService.class, service, props);

        Dictionary<String, Object> cmdProps = new Hashtable<>();
        cmdProps.put("osgi.command.scope", "sales");
        cmdProps.put("osgi.command.function", new String[] {"list", "check"});
        commandsRegistration = context.registerService(Object.class, new SalesCommands(service), cmdProps);

        System.out.println("[sales] SalesService registered");
    }

    @Override
    public void stop() {
        commandsRegistration.unregister();
        serviceRegistration.unregister();
        System.out.println("[sales] SalesService unregistered");
    }
}
