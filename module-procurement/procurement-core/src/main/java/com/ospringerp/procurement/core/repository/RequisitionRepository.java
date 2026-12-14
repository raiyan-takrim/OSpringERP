package com.ospringerp.procurement.core.repository;

import com.ospringerp.procurement.api.PurchaseRequisition;
import java.util.List;
import java.util.Optional;

/** Storage abstraction for purchase requisitions. */
public interface RequisitionRepository {

    List<PurchaseRequisition> findAll();

    Optional<PurchaseRequisition> findById(String id);

    PurchaseRequisition save(PurchaseRequisition requisition);
}
