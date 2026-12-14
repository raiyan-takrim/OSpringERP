package com.ospringerp.inventory.core.repository;

import com.ospringerp.inventory.api.DeliveryOrder;
import java.util.List;
import java.util.Optional;

/** Storage abstraction for delivery orders. */
public interface DeliveryOrderRepository {

    List<DeliveryOrder> findAll();

    Optional<DeliveryOrder> findById(String id);

    DeliveryOrder save(DeliveryOrder deliveryOrder);
}
