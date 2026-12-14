package com.ospringerp.procurement.core.repository;

import com.ospringerp.procurement.api.Vendor;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

/** Thread-safe in-memory store, ordered by vendor id. */
public class InMemoryVendorRepository implements VendorRepository {

    private final Map<String, Vendor> vendors = new ConcurrentSkipListMap<>();

    @Override
    public List<Vendor> findAll() {
        return List.copyOf(vendors.values());
    }

    @Override
    public Optional<Vendor> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(vendors.get(id));
    }

    @Override
    public Vendor save(Vendor vendor) {
        vendors.put(vendor.id(), vendor);
        return vendor;
    }
}
