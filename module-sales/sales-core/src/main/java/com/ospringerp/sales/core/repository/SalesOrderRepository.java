package com.ospringerp.sales.core.repository;

import com.ospringerp.sales.api.SalesOrder;
import java.util.List;
import java.util.Optional;

/** Storage abstraction for sales orders. */
public interface SalesOrderRepository {

    List<SalesOrder> findAll();

    Optional<SalesOrder> findById(String id);

    SalesOrder save(SalesOrder order);

    void deleteById(String id);
}
