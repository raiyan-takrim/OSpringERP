package com.ospringerp.invoicing.api;

import com.ospringerp.common.Money;
import java.time.LocalDate;

/**
 * A reminder sent to a customer about an overdue invoice. Values are as they were on the sent date.
 *
 * @param id e.g. "REM-001"
 */
public record Reminder(String id, String invoiceId, String customerId, String customerName, LocalDate sentDate,
                       LocalDate dueDate, long daysOverdue, Money amountDue) {
}
