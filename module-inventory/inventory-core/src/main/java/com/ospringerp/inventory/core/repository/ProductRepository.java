package com.ospringerp.inventory.core.repository;

import com.ospringerp.inventory.api.Product;
import java.util.List;
import java.util.Optional;

/**
 * Storage abstraction for products. Today: {@link InMemoryProductRepository}.
 * An H2/JDBC implementation can be added later without touching the service.
 */
public interface ProductRepository {

    List<Product> findAll();

    Optional<Product> findById(String id);

    Product save(Product product);
}
