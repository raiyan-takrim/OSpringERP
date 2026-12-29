package com.ospringerp.inventory.core.repository;

import com.ospringerp.inventory.api.DeliveryOrder;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

/** Thread-safe in-memory store, ordered by delivery order id. */
public class InMemoryDeliveryOrderRepository implements Repository<DeliveryOrder> {

    private final Map<String, DeliveryOrder> deliveryOrders = new ConcurrentSkipListMap<>();

    @Override
    public List<DeliveryOrder> findAll() {
        return List.copyOf(deliveryOrders.values());
    }

    @Override
    public Optional<DeliveryOrder> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(deliveryOrders.get(id));
    }

    @Override
    public DeliveryOrder save(DeliveryOrder deliveryOrder) {
        deliveryOrders.put(deliveryOrder.id(), deliveryOrder);
        return deliveryOrder;
    }
}
