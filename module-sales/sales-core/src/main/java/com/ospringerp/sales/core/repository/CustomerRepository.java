package com.ospringerp.sales.core.repository;

import com.ospringerp.sales.api.Customer;
import java.util.List;
import java.util.Optional;

/** Storage abstraction for customers. */
public interface CustomerRepository {

    List<Customer> findAll();

    Optional<Customer> findById(String id);

    Customer save(Customer customer);
}
