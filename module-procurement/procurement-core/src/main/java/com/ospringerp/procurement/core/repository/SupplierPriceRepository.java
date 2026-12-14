package com.ospringerp.procurement.core.repository;

import com.ospringerp.procurement.api.SupplierPrice;
import java.util.List;

/** Storage abstraction for the supplier price list (vendor + product = one entry). */
public interface SupplierPriceRepository {

    /** All entries, ordered by vendor id, then product id. */
    List<SupplierPrice> findAll();

    /** Every vendor that sells this product. */
    List<SupplierPrice> findByProduct(String productId);

    /** Adds the entry, or replaces the one for the same vendor and product. */
    SupplierPrice save(SupplierPrice price);
}
