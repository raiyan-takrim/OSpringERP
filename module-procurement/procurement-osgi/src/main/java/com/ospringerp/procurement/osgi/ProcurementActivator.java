package com.ospringerp.procurement.osgi;

import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.osgi.support.RequiredServices;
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
import java.util.Dictionary;
import java.util.Hashtable;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

/**
 * OSGi wiring for Procurement: ProcurementService and the {@code procurement:*} Gogo commands are registered only while
 * BOTH InventoryService and InvoicingService are available (via {@link RequiredServices}).
 * Gogo command names come from {@link ProcurementCommands#FUNCTIONS}.
 */
public class ProcurementActivator implements BundleActivator, RequiredServices.Lifecycle {

    private BundleContext context;
    private PurchaseOrderRepository purchaseOrders;
    private VendorRepository vendors;
    private RequisitionRepository requisitions;
    private SupplierPriceRepository supplierPrices;
    private RequiredServices required;

    private ServiceRegistration<ProcurementService> serviceRegistration;
    private ServiceRegistration<?> commandsRegistration;

    @Override
    public void start(BundleContext context) {
        this.context = context;
        purchaseOrders = new InMemoryPurchaseOrderRepository(); // data survives restarts of other modules
        vendors = new InMemoryVendorRepository();
        requisitions = new InMemoryRequisitionRepository();
        supplierPrices = new InMemorySupplierPriceRepository();
        ProcurementSeedData.load(purchaseOrders, vendors, requisitions, supplierPrices);
        required = new RequiredServices(context, "procurement", this,
                InventoryService.class, InvoicingService.class);
        required.open();
    }

    @Override
    public void stop(BundleContext context) {
        required.close();
    }

    @Override
    public void start(RequiredServices.Services services) {
        ProcurementService service = new ProcurementServiceImpl(purchaseOrders, vendors, requisitions, supplierPrices,
                services.get(InventoryService.class), services.get(InvoicingService.class));

        Dictionary<String, Object> props = new Hashtable<>();
        props.put("module", "procurement");
        serviceRegistration = context.registerService(ProcurementService.class, service, props);

        Dictionary<String, Object> cmdProps = new Hashtable<>();
        cmdProps.put("osgi.command.scope", "procurement");
        cmdProps.put("osgi.command.function", ProcurementCommands.FUNCTIONS);
        commandsRegistration = context.registerService(Object.class, new ProcurementCommands(service), cmdProps);

        System.out.println("[procurement] ProcurementService registered");
    }

    @Override
    public void stop() {
        commandsRegistration.unregister();
        serviceRegistration.unregister();
        System.out.println("[procurement] ProcurementService unregistered");
    }
}
