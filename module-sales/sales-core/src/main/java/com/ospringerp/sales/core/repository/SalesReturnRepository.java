package com.ospringerp.sales.core.repository;

import com.ospringerp.sales.api.SalesReturn;
import java.util.List;
import java.util.Optional;

/** Storage abstraction for processed sales returns. */
public interface SalesReturnRepository {

    List<SalesReturn> findAll();

    Optional<SalesReturn> findById(String id);

    List<SalesReturn> findByOrderId(String orderId);

    SalesReturn save(SalesReturn salesReturn);
}
