package com.ospringerp.accounting.spring;

import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.accounting.core.repository.InMemoryAccountRepository;
import com.ospringerp.accounting.core.repository.InMemoryJournalEntryRepository;
import com.ospringerp.accounting.core.repository.JournalEntryRepository;
import com.ospringerp.accounting.core.repository.AccountRepository;
import com.ospringerp.accounting.core.seed.AccountingSeedData;
import com.ospringerp.accounting.core.service.AccountingServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Spring wiring for Accounting (PLACEHOLDER - owner replaces). */
@Configuration
public class AccountingConfig {

    @Bean
    public AccountRepository accountingAccountRepository() {
        AccountRepository repository = new InMemoryAccountRepository();
        AccountingSeedData.load(repository);
        return repository;
    }

    @Bean
    public JournalEntryRepository accountingJournalEntryRepository() {
        return new InMemoryJournalEntryRepository();
    }

    @Bean
    public AccountingService accountingService(AccountRepository accountingAccountRepository,
                                               JournalEntryRepository accountingJournalEntryRepository) {
        return new AccountingServiceImpl(accountingAccountRepository, accountingJournalEntryRepository);
    }
}
