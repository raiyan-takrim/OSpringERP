package com.ospringerp.accounting.api;

import java.math.BigDecimal;

/**
 * A tax code, e.g. Malaysian SST.
 *
 * @param code        short unique code, e.g. "SST-10"
 * @param ratePercent rate in percent, 0-100, e.g. 10.00 for 10 %
 */
public record TaxCode(String code, String description, BigDecimal ratePercent) {
}
