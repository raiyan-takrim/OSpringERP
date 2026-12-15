package com.ospringerp.accounting.api;

import java.time.LocalDate;
import java.time.YearMonth;

/** A closed (locked) accounting period: no journal entry may be dated in it. */
public record ClosedPeriod(YearMonth period, LocalDate closedOn) {
}
