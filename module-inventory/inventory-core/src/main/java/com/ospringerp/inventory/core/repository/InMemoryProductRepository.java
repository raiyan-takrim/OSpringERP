package com.ospringerp.inventory.core.repository;

import com.ospringerp.inventory.api.Product;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

/** Thread-safe in-memory store, ordered by product id. Data is lost when the program exits. */
public class InMemoryProductRepository implements Repository<Product> {

    private final Map<String, Product> products = new ConcurrentSkipListMap<>();

    @Override
    public List<Product> findAll() {
        return List.copyOf(products.values());
    }

    @Override
    public Optional<Product> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(products.get(id));
    }

    @Override
    public Product save(Product product) {
        products.put(product.id(), product);
        return product;
    }
}
