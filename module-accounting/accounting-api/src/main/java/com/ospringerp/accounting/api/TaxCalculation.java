package com.ospringerp.accounting.api;

import com.ospringerp.common.Money;

/**
 * Result of applying a tax code to a net amount: {@code gross = net + tax}.
 * Tax is rounded half-up to the sen.
 */
public record TaxCalculation(TaxCode taxCode, Money net, Money tax, Money gross) {
}
