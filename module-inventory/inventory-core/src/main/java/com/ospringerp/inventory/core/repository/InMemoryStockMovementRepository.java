package com.ospringerp.inventory.core.repository;

import com.ospringerp.inventory.api.StockMovement;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

public class InMemoryStockMovementRepository implements Repository<StockMovement> {
    private final Map<String, StockMovement> stockMovementRecords = new ConcurrentSkipListMap<>();

    @Override
    public List<StockMovement> findAll() {
        return List.copyOf(stockMovementRecords.values());
    }

    @Override
    public Optional<StockMovement> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(stockMovementRecords.get(id));
    }

    @Override
    public StockMovement save(StockMovement stockMovementRecord) {
        stockMovementRecords.put(stockMovementRecord.id(), stockMovementRecord);
        return stockMovementRecord;
    }
}
