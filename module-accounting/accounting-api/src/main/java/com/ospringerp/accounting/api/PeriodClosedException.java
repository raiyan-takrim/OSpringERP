package com.ospringerp.accounting.api;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Thrown by {@code postJournalEntry} when the entry is dated in a closed accounting period.
 * <p>
 * It extends {@link IllegalArgumentException}, the exception the frozen contract already declares, so callers
 * such as Invoicing need no change; they may catch this subtype to tell the user to pick another date.
 */
public class PeriodClosedException extends IllegalArgumentException {

    private final YearMonth period;

    public PeriodClosedException(YearMonth period, LocalDate date) {
        super("Accounting period " + period + " is closed: no postings allowed on " + date);
        this.period = period;
    }

    public YearMonth period() {
        return period;
    }
}
