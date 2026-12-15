package com.ospringerp.accounting.spring;

import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.accounting.core.export.ReportExporter;
import com.ospringerp.accounting.core.repository.AccountRepository;
import com.ospringerp.accounting.core.repository.ClosedPeriodRepository;
import com.ospringerp.accounting.core.repository.InMemoryAccountRepository;
import com.ospringerp.accounting.core.repository.InMemoryClosedPeriodRepository;
import com.ospringerp.accounting.core.repository.InMemoryJournalEntryRepository;
import com.ospringerp.accounting.core.repository.InMemoryTaxCodeRepository;
import com.ospringerp.accounting.core.repository.JournalEntryRepository;
import com.ospringerp.accounting.core.repository.TaxCodeRepository;
import com.ospringerp.accounting.core.seed.AccountingSeedData;
import com.ospringerp.accounting.core.service.AccountingServiceImpl;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring wiring for Accounting. Every bean name starts with "accounting" (shared application context).
 * The same objects are created by hand in the OSGi {@code AccountingActivator}.
 */
@Configuration
public class AccountingConfig {

    @Bean
    public AccountRepository accountingAccountRepository() {
        AccountRepository repository = new InMemoryAccountRepository();
        AccountingSeedData.accounts().forEach(repository::save);
        return repository;
    }

    @Bean
    public JournalEntryRepository accountingJournalEntryRepository() {
        JournalEntryRepository repository = new InMemoryJournalEntryRepository();
        AccountingSeedData.journalEntries().forEach(repository::save);
        return repository;
    }

    @Bean
    public TaxCodeRepository accountingTaxCodeRepository() {
        TaxCodeRepository repository = new InMemoryTaxCodeRepository();
        AccountingSeedData.taxCodes().forEach(repository::save);
        return repository;
    }

    @Bean
    public ClosedPeriodRepository accountingClosedPeriodRepository() {
        return new InMemoryClosedPeriodRepository();
    }

    @Bean
    public AccountingService accountingService(AccountRepository accountingAccountRepository,
                                               JournalEntryRepository accountingJournalEntryRepository,
                                               TaxCodeRepository accountingTaxCodeRepository,
                                               ClosedPeriodRepository accountingClosedPeriodRepository) {
        return new AccountingServiceImpl(accountingAccountRepository, accountingJournalEntryRepository,
                accountingTaxCodeRepository, accountingClosedPeriodRepository);
    }

    /** Writes exported reports to {@code accounting.export-dir} (default: {@code exports} in the working folder). */
    @Bean
    public ReportExporter accountingReportExporter(AccountingService accountingService,
                                                   @Value("${accounting.export-dir:exports}") String exportDir) {
        return new ReportExporter(accountingService, Path.of(exportDir));
    }
}
