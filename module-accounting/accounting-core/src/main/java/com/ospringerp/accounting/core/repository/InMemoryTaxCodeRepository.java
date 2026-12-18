package com.ospringerp.accounting.core.repository;

import com.ospringerp.accounting.api.TaxCode;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

/** Thread-safe in-memory store, ordered by code. */
public class InMemoryTaxCodeRepository implements TaxCodeRepository {

    private final Map<String, TaxCode> store = new ConcurrentSkipListMap<>();

    @Override
    public List<TaxCode> findAll() {
        return List.copyOf(store.values());
    }

    @Override
    public Optional<TaxCode> findByCode(String code) {
        return code == null ? Optional.empty() : Optional.ofNullable(store.get(code));
    }

    @Override
    public TaxCode save(TaxCode taxCode) {
        store.put(taxCode.code(), taxCode);
        return taxCode;
    }
}
