package com.ospringerp.procurement.core.repository;

import com.ospringerp.procurement.api.Vendor;
import java.util.List;
import java.util.Optional;

/** Storage abstraction for vendors. */
public interface VendorRepository {

    List<Vendor> findAll();

    Optional<Vendor> findById(String id);

    Vendor save(Vendor vendor);
}
