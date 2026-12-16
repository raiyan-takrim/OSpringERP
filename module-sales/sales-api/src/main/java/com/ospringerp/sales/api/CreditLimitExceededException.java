package com.ospringerp.sales.api;

/**
 * Thrown when confirming a sales order would push a customer's projected exposure above their credit limit
 * (UC-SAL-03).
 */
public class CreditLimitExceededException extends IllegalStateException {

    private final CreditCheckResult result;

    public CreditLimitExceededException(CreditCheckResult result) {
        super(String.format(
                "Credit limit exceeded for %s (%s): outstanding %s + order %s = %s exceeds limit %s by %s",
                result.customerId(), result.customerName(), result.currentOutstanding(),
                result.orderTotal(), result.projectedTotal(), result.creditLimit(), result.exceededBy()));
        this.result = result;
    }

    public CreditCheckResult result() {
        return result;
    }
}
