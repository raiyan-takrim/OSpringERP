package com.ospringerp.accounting.core.repository;

import com.ospringerp.accounting.api.TaxCode;
import java.util.List;
import java.util.Optional;

/** Storage abstraction for tax codes. */
public interface TaxCodeRepository {

    /** All tax codes, ordered by code. */
    List<TaxCode> findAll();

    Optional<TaxCode> findByCode(String code);

    TaxCode save(TaxCode taxCode);
}
