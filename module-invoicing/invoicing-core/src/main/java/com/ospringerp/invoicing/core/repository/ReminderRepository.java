package com.ospringerp.invoicing.core.repository;

import com.ospringerp.invoicing.api.Reminder;
import java.util.List;

/** Storage abstraction for sent reminders. Reminders are never changed or deleted. */
public interface ReminderRepository {

    List<Reminder> findAll();

    Reminder save(Reminder reminder);
}
