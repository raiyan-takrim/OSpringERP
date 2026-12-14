package com.ospringerp.invoicing.core.repository;

import com.ospringerp.invoicing.api.Invoice;
import java.util.List;
import java.util.Optional;

/** Storage abstraction for invoices. */
public interface InvoiceRepository {

    List<Invoice> findAll();

    Optional<Invoice> findById(String id);

    Invoice save(Invoice entity);
}
