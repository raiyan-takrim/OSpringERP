package com.ospringerp.procurement.core.repository;

import com.ospringerp.procurement.api.PurchaseRequisition;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

/** Thread-safe in-memory store, ordered by id. */
public class InMemoryRequisitionRepository implements RequisitionRepository {

    private final Map<String, PurchaseRequisition> store = new ConcurrentSkipListMap<>();

    @Override
    public List<PurchaseRequisition> findAll() {
        return List.copyOf(store.values());
    }

    @Override
    public Optional<PurchaseRequisition> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(store.get(id));
    }

    @Override
    public PurchaseRequisition save(PurchaseRequisition requisition) {
        store.put(requisition.id(), requisition);
        return requisition;
    }
}
