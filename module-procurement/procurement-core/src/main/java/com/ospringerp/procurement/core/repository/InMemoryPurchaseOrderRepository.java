package com.ospringerp.procurement.core.repository;

import com.ospringerp.procurement.api.PurchaseOrder;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

/** Thread-safe in-memory store, ordered by id. */
public class InMemoryPurchaseOrderRepository implements PurchaseOrderRepository {

    private final Map<String, PurchaseOrder> store = new ConcurrentSkipListMap<>();

    @Override
    public List<PurchaseOrder> findAll() {
        return List.copyOf(store.values());
    }

    @Override
    public Optional<PurchaseOrder> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(store.get(id));
    }

    @Override
    public PurchaseOrder save(PurchaseOrder entity) {
        store.put(entity.id(), entity);
        return entity;
    }

    @Override
    public void delete(String id) {
        store.remove(id);
    }
}
