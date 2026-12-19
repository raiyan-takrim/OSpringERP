package com.ospringerp.sales.core.repository;

import com.ospringerp.sales.api.SalesReturn;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

/** Thread-safe in-memory store for sales returns, ordered by return id. */
public class InMemorySalesReturnRepository implements SalesReturnRepository {

    private final Map<String, SalesReturn> returns = new ConcurrentSkipListMap<>();

    @Override
    public List<SalesReturn> findAll() {
        return List.copyOf(returns.values());
    }

    @Override
    public Optional<SalesReturn> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(returns.get(id));
    }

    @Override
    public List<SalesReturn> findByOrderId(String orderId) {
        if (orderId == null) {
            return List.of();
        }
        return returns.values().stream()
                .filter(r -> r.orderId().equals(orderId))
                .toList();
    }

    @Override
    public SalesReturn save(SalesReturn salesReturn) {
        returns.put(salesReturn.id(), salesReturn);
        return salesReturn;
    }
}
