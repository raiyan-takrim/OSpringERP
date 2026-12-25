package com.ospringerp.accounting.core.repository;

import com.ospringerp.accounting.api.JournalEntry;
import java.util.List;
import java.util.Optional;

/** Storage abstraction for posted journal entries. */
public interface JournalEntryRepository {

    /** All entries, ordered by id. */
    List<JournalEntry> findAll();

    Optional<JournalEntry> findById(String id);

    JournalEntry save(JournalEntry entry);
}
