package com.ospringerp.accounting.core.repository;

import com.ospringerp.accounting.api.Account;
import java.util.List;
import java.util.Optional;

/** Storage abstraction for accounts. */
public interface AccountRepository {

    List<Account> findAll();

    Optional<Account> findById(String id);

    Account save(Account entity);
}
