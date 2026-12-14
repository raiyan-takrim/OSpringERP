package com.ospringerp.accounting.core.repository;

import com.ospringerp.accounting.api.Account;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

/** Thread-safe in-memory store, ordered by id. */
public class InMemoryAccountRepository implements AccountRepository {

    private final Map<String, Account> store = new ConcurrentSkipListMap<>();

    @Override
    public List<Account> findAll() {
        return List.copyOf(store.values());
    }

    @Override
    public Optional<Account> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(store.get(id));
    }

    @Override
    public Account save(Account entity) {
        store.put(entity.id(), entity);
        return entity;
    }
}
