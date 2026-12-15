package com.ospringerp.accounting.osgi;

import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.accounting.core.export.ReportExporter;
import com.ospringerp.accounting.core.repository.AccountRepository;
import com.ospringerp.accounting.core.repository.InMemoryAccountRepository;
import com.ospringerp.accounting.core.repository.InMemoryClosedPeriodRepository;
import com.ospringerp.accounting.core.repository.InMemoryJournalEntryRepository;
import com.ospringerp.accounting.core.repository.InMemoryTaxCodeRepository;
import com.ospringerp.accounting.core.repository.JournalEntryRepository;
import com.ospringerp.accounting.core.repository.TaxCodeRepository;
import com.ospringerp.accounting.core.seed.AccountingSeedData;
import com.ospringerp.accounting.core.service.AccountingServiceImpl;
import java.nio.file.Path;
import java.util.Dictionary;
import java.util.Hashtable;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

/**
 * OSGi wiring for Accounting: creates the same objects as the Spring {@code AccountingConfig}, then registers
 * {@link AccountingService} (used by Invoicing) and the {@code accounting:*} Gogo commands.
 * Accounting uses no other module, so it needs no RequiredServices: it starts as soon as the bundle starts.
 */
public class AccountingActivator implements BundleActivator {

    /** Framework/system property for the export folder; same name as the Spring property. Default "exports". */
    static final String EXPORT_DIR_PROPERTY = "accounting.export-dir";

    private ServiceRegistration<AccountingService> serviceRegistration;
    private ServiceRegistration<?> commandsRegistration;

    @Override
    public void start(BundleContext context) {
        AccountRepository accounts = new InMemoryAccountRepository();
        JournalEntryRepository journalEntries = new InMemoryJournalEntryRepository();
        TaxCodeRepository taxCodes = new InMemoryTaxCodeRepository();
        AccountingSeedData.load(accounts, journalEntries, taxCodes);
        AccountingService service = new AccountingServiceImpl(accounts, journalEntries, taxCodes,
                new InMemoryClosedPeriodRepository());

        Dictionary<String, Object> props = new Hashtable<>();
        props.put("module", "accounting");
        serviceRegistration = context.registerService(AccountingService.class, service, props);

        Dictionary<String, Object> cmdProps = new Hashtable<>();
        cmdProps.put("osgi.command.scope", "accounting");
        cmdProps.put("osgi.command.function", AccountingCommands.FUNCTIONS);
        String exportDir = context.getProperty(EXPORT_DIR_PROPERTY);
        ReportExporter exporter = new ReportExporter(service, Path.of(exportDir == null ? "exports" : exportDir));
        commandsRegistration = context.registerService(Object.class, new AccountingCommands(service, exporter),
                cmdProps);

        System.out.println("[accounting] AccountingService registered");
    }

    @Override
    public void stop(BundleContext context) {
        if (commandsRegistration != null) {
            commandsRegistration.unregister();
        }
        if (serviceRegistration != null) {
            serviceRegistration.unregister();
        }
        System.out.println("[accounting] AccountingService unregistered");
    }
}
