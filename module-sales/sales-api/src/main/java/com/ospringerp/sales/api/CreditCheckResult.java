package com.ospringerp.sales.api;

import com.ospringerp.common.Money;
import java.util.Objects;

/**
 * Result of checking a customer's credit limit against current unpaid invoices plus a proposed order total
 * (UC-SAL-03).
 */
public record CreditCheckResult(
        String customerId,
        String customerName,
        Money creditLimit,
        Money currentOutstanding,
        Money orderTotal,
        Money projectedTotal,
        boolean withinLimit,
        Money exceededBy) {

    public CreditCheckResult {
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(customerName, "customerName");
        Objects.requireNonNull(creditLimit, "creditLimit");
        Objects.requireNonNull(currentOutstanding, "currentOutstanding");
        Objects.requireNonNull(orderTotal, "orderTotal");
        Objects.requireNonNull(projectedTotal, "projectedTotal");
        Objects.requireNonNull(exceededBy, "exceededBy");
    }

    public static CreditCheckResult evaluate(Customer customer, Money currentOutstanding, Money orderTotal) {
        Money projected = currentOutstanding.plus(orderTotal);
        boolean within = projected.compareTo(customer.creditLimit()) <= 0;
        Money exceeded = within ? Money.ZERO : projected.minus(customer.creditLimit());
        return new CreditCheckResult(customer.id(), customer.name(), customer.creditLimit(),
                currentOutstanding, orderTotal, projected, within, exceeded);
    }
}
