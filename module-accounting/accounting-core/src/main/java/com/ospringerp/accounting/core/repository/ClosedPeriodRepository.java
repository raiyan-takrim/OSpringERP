package com.ospringerp.accounting.core.repository;

import com.ospringerp.accounting.api.ClosedPeriod;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

/** Storage abstraction for closed accounting periods. */
public interface ClosedPeriodRepository {

    /** All closed periods, oldest first. */
    List<ClosedPeriod> findAll();

    Optional<ClosedPeriod> findByPeriod(YearMonth period);

    ClosedPeriod save(ClosedPeriod closedPeriod);

    void delete(YearMonth period);
}
