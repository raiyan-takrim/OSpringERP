package com.ospringerp.invoicing.spring;

import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.invoicing.core.repository.InMemoryInvoiceRepository;
import com.ospringerp.invoicing.core.repository.InvoiceRepository;
import com.ospringerp.invoicing.core.seed.InvoicingSeedData;
import com.ospringerp.invoicing.core.service.InvoicingServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Spring wiring for Invoicing (PLACEHOLDER - owner replaces). */
@Configuration
public class InvoicingConfig {

    @Bean
    public InvoiceRepository invoicingInvoiceRepository() {
        InvoiceRepository repository = new InMemoryInvoiceRepository();
        InvoicingSeedData.load(repository);
        return repository;
    }

    @Bean
    public InvoicingService invoicingService(InvoiceRepository invoicingInvoiceRepository,
                                             AccountingService accountingService) {
        return new InvoicingServiceImpl(invoicingInvoiceRepository, accountingService);
    }
}
