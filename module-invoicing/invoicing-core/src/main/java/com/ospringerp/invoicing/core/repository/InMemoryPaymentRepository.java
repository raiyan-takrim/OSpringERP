package com.ospringerp.invoicing.core.repository;

import com.ospringerp.invoicing.api.Payment;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;

/** Thread-safe in-memory store, ordered by id. */
public class InMemoryPaymentRepository implements PaymentRepository {

    private final Map<String, Payment> store = new ConcurrentSkipListMap<>();

    @Override
    public List<Payment> findAll() {
        return List.copyOf(store.values());
    }

    @Override
    public Payment save(Payment payment) {
        store.put(payment.id(), payment);
        return payment;
    }
}
