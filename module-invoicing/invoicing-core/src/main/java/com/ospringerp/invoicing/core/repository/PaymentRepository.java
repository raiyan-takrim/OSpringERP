package com.ospringerp.invoicing.core.repository;

import com.ospringerp.invoicing.api.Payment;
import java.util.List;

/** Storage abstraction for payments. Payments are never changed or deleted. */
public interface PaymentRepository {

    List<Payment> findAll();

    Payment save(Payment payment);
}
