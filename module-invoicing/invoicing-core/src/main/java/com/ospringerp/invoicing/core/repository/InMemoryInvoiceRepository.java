package com.ospringerp.invoicing.core.repository;

import com.ospringerp.invoicing.api.Invoice;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

/** Thread-safe in-memory store, ordered by id. */
public class InMemoryInvoiceRepository implements InvoiceRepository {

    private final Map<String, Invoice> store = new ConcurrentSkipListMap<>();

    @Override
    public List<Invoice> findAll() {
        return List.copyOf(store.values());
    }

    @Override
    public Optional<Invoice> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(store.get(id));
    }

    @Override
    public Invoice save(Invoice entity) {
        store.put(entity.id(), entity);
        return entity;
    }
}
