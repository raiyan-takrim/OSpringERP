package com.ospringerp.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void roundsToTwoDecimalsAndFormatsAsRinggit() {
        assertEquals("RM 1,234.57", Money.of("1234.567").toString());
    }

    @Test
    void arithmetic() {
        Money price = Money.of("19.90");
        assertEquals(Money.of("59.70"), price.times(3));
        assertEquals(Money.of("39.80"), price.plus(price));
        assertTrue(Money.ZERO.minus(price).isNegative());
    }
}
