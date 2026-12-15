package com.ospringerp.invoicing.osgi;

import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.invoicing.core.repository.InMemoryInvoiceRepository;
import com.ospringerp.invoicing.core.repository.InMemoryPaymentRepository;
import com.ospringerp.invoicing.core.repository.InMemoryReminderRepository;
import com.ospringerp.invoicing.core.repository.InvoiceRepository;
import com.ospringerp.invoicing.core.repository.PaymentRepository;
import com.ospringerp.invoicing.core.repository.ReminderRepository;
import com.ospringerp.invoicing.core.seed.InvoicingSeedData;
import com.ospringerp.invoicing.core.service.InvoicingServiceImpl;
import com.ospringerp.osgi.support.RequiredServices;
import java.util.Dictionary;
import java.util.Hashtable;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

/**
 * OSGi wiring for Invoicing: InvoicingService and {@code invoicing:list} are registered only while
 * AccountingService is available (via {@link RequiredServices}). Add new Gogo commands to the
 * {@code osgi.command.function} list below.
 */
public class InvoicingActivator implements BundleActivator, RequiredServices.Lifecycle {

    private BundleContext context;
    private InvoiceRepository repository;
    private PaymentRepository payments;
    private ReminderRepository reminders;
    private RequiredServices required;

    private ServiceRegistration<InvoicingService> serviceRegistration;
    private ServiceRegistration<?> commandsRegistration;

    @Override
    public void start(BundleContext context) {
        this.context = context;
        repository = new InMemoryInvoiceRepository(); // data survives Accounting restarts
        InvoicingSeedData.load(repository);
        payments = new InMemoryPaymentRepository();
        InvoicingSeedData.loadPayments(payments);
        reminders = new InMemoryReminderRepository();
        required = new RequiredServices(context, "invoicing", this, AccountingService.class);
        required.open();
    }

    @Override
    public void stop(BundleContext context) {
        required.close();
    }

    @Override
    public void start(RequiredServices.Services services) {
        InvoicingService service = new InvoicingServiceImpl(repository, payments, reminders,
                services.get(AccountingService.class));

        Dictionary<String, Object> props = new Hashtable<>();
        props.put("module", "invoicing");
        serviceRegistration = context.registerService(InvoicingService.class, service, props);

        Dictionary<String, Object> cmdProps = new Hashtable<>();
        cmdProps.put("osgi.command.scope", "invoicing");
        cmdProps.put("osgi.command.function", new String[] {"list"});
        commandsRegistration = context.registerService(Object.class, new InvoicingCommands(service), cmdProps);

        System.out.println("[invoicing] InvoicingService registered");
    }

    @Override
    public void stop() {
        commandsRegistration.unregister();
        serviceRegistration.unregister();
        System.out.println("[invoicing] InvoicingService unregistered");
    }
}
