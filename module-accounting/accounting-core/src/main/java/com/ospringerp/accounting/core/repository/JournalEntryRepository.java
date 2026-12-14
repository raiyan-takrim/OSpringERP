package com.ospringerp.accounting.core.repository;

import com.ospringerp.accounting.api.JournalEntry;
import java.util.List;

/** Storage abstraction for posted journal entries. */
public interface JournalEntryRepository {

    List<JournalEntry> findAll();

    JournalEntry save(JournalEntry entry);
}
