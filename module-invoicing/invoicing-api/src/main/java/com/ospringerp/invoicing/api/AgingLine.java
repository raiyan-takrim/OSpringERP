package com.ospringerp.invoicing.api;

import com.ospringerp.common.Money;

/** Unpaid amounts of one partner, grouped by days overdue. */
public record AgingLine(String partnerId, String partnerName, Money current, Money days1To30, Money days31To60,
                        Money days61To90, Money over90) {

    public Money total() {
        return current.plus(days1To30).plus(days31To60).plus(days61To90).plus(over90);
    }
}
