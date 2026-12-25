package com.ospringerp.accounting.core.repository;

import com.ospringerp.accounting.api.ClosedPeriod;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

/** Thread-safe in-memory store, ordered by period. */
public class InMemoryClosedPeriodRepository implements ClosedPeriodRepository {

    private final Map<YearMonth, ClosedPeriod> store = new ConcurrentSkipListMap<>();

    @Override
    public List<ClosedPeriod> findAll() {
        return List.copyOf(store.values());
    }

    @Override
    public Optional<ClosedPeriod> findByPeriod(YearMonth period) {
        return period == null ? Optional.empty() : Optional.ofNullable(store.get(period));
    }

    @Override
    public ClosedPeriod save(ClosedPeriod closedPeriod) {
        store.put(closedPeriod.period(), closedPeriod);
        return closedPeriod;
    }

    @Override
    public void delete(YearMonth period) {
        store.remove(period);
    }
}
