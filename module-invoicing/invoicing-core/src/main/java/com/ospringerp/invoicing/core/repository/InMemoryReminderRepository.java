package com.ospringerp.invoicing.core.repository;

import com.ospringerp.invoicing.api.Reminder;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;

/** Thread-safe in-memory store, ordered by id. */
public class InMemoryReminderRepository implements ReminderRepository {

    private final Map<String, Reminder> store = new ConcurrentSkipListMap<>();

    @Override
    public List<Reminder> findAll() {
        return List.copyOf(store.values());
    }

    @Override
    public Reminder save(Reminder reminder) {
        store.put(reminder.id(), reminder);
        return reminder;
    }
}
