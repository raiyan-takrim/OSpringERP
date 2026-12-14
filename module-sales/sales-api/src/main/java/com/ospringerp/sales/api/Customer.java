package com.ospringerp.sales.api;

import com.ospringerp.common.Money;

/**
 * A customer. <b>Owned by Sales</b>: this is the ONLY Customer class in the system.
 * Other modules (e.g. Invoicing) store the customer {@code id} (plus a copy of the name for display)
 * and never define their own Customer class.
 *
 * @param id          e.g. "C-001"
 * @param name        legal / display name
 * @param creditLimit maximum unpaid amount allowed (for "Check customer credit limit on confirmation")
 */
public record Customer(String id, String name, Money creditLimit) {
}
