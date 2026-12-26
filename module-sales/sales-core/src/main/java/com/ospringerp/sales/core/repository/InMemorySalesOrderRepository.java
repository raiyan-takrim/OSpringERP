package com.ospringerp.sales.core.repository;

import com.ospringerp.sales.api.SalesOrder;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

/** Thread-safe in-memory store, ordered by order id. */
public class InMemorySalesOrderRepository implements SalesOrderRepository {

    private final Map<String, SalesOrder> orders = new ConcurrentSkipListMap<>();

    @Override
    public List<SalesOrder> findAll() {
        return List.copyOf(orders.values());
    }

    @Override
    public Optional<SalesOrder> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(orders.get(id));
    }

    @Override
    public SalesOrder save(SalesOrder order) {
        orders.put(order.id(), order);
        return order;
    }

    @Override
    public void deleteById(String id) {
        if (id != null) {
            orders.remove(id);
        }
    }
}
