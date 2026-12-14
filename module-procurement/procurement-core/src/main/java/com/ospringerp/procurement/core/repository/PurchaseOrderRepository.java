package com.ospringerp.procurement.core.repository;

import com.ospringerp.procurement.api.PurchaseOrder;
import java.util.List;
import java.util.Optional;

/** Storage abstraction for purchase orders. */
public interface PurchaseOrderRepository {

    List<PurchaseOrder> findAll();

    Optional<PurchaseOrder> findById(String id);

    PurchaseOrder save(PurchaseOrder entity);

    /** Removes the purchase order; does nothing if the id is unknown. */
    void delete(String id);
}
