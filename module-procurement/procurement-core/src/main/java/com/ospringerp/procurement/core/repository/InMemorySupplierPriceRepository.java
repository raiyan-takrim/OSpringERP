package com.ospringerp.procurement.core.repository;

import com.ospringerp.procurement.api.SupplierPrice;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;

/** Thread-safe in-memory store, keyed and ordered by "vendorId|productId". */
public class InMemorySupplierPriceRepository implements SupplierPriceRepository {

    private final Map<String, SupplierPrice> store = new ConcurrentSkipListMap<>();

    @Override
    public List<SupplierPrice> findAll() {
        return List.copyOf(store.values());
    }

    @Override
    public List<SupplierPrice> findByProduct(String productId) {
        return store.values().stream().filter(p -> p.productId().equals(productId)).toList();
    }

    @Override
    public SupplierPrice save(SupplierPrice price) {
        store.put(price.vendorId() + "|" + price.productId(), price);
        return price;
    }
}
