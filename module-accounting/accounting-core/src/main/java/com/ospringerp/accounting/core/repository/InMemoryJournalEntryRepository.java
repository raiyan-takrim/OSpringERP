package com.ospringerp.accounting.core.repository;

import com.ospringerp.accounting.api.JournalEntry;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

/** Thread-safe in-memory store, ordered by entry id. */
public class InMemoryJournalEntryRepository implements JournalEntryRepository {

    private final Map<String, JournalEntry> entries = new ConcurrentSkipListMap<>();

    @Override
    public List<JournalEntry> findAll() {
        return List.copyOf(entries.values());
    }

    @Override
    public Optional<JournalEntry> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(entries.get(id));
    }

    @Override
    public JournalEntry save(JournalEntry entry) {
        entries.put(entry.id(), entry);
        return entry;
    }
}
