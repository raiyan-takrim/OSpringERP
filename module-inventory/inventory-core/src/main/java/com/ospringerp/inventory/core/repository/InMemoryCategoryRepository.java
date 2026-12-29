package com.ospringerp.inventory.core.repository;

import com.ospringerp.inventory.api.Category;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

public class InMemoryCategoryRepository implements Repository<Category> {
    private final Map<String, Category> categories = new ConcurrentSkipListMap<>();

    @Override
    public List<Category> findAll() {
        return List.copyOf(categories.values());
    }

    @Override
    public Optional<Category> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(categories.get(id));
    }

    @Override
    public Category save(Category category) {
        categories.put(category.id(), category);
        return category;
    }
}
