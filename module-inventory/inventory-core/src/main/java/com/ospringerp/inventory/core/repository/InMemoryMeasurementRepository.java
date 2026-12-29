package com.ospringerp.inventory.core.repository;

import com.ospringerp.inventory.api.Category;
import com.ospringerp.inventory.api.UnitOfMeasurement;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

public class InMemoryMeasurementRepository implements Repository<UnitOfMeasurement> {
    private final Map<String, UnitOfMeasurement> unitsOfMeasurement = new ConcurrentSkipListMap<>();

    @Override
    public List<UnitOfMeasurement> findAll() {
        return List.copyOf(unitsOfMeasurement.values());
    }

    @Override
    public Optional<UnitOfMeasurement> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(unitsOfMeasurement.get(id));
    }

    @Override
    public UnitOfMeasurement save(UnitOfMeasurement unit) {
        unitsOfMeasurement.put(unit.id(), unit);
        return unit;
    }
}
