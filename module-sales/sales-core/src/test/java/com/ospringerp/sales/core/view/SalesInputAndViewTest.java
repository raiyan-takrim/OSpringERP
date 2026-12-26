package com.ospringerp.sales.core.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ospringerp.common.Money;
import com.ospringerp.sales.api.CreditCheckResult;
import com.ospringerp.sales.api.Customer;
import com.ospringerp.sales.api.OrderLine;
import com.ospringerp.sales.core.seed.SalesSeedData;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SalesInputAndViewTest {

    @Test
    @DisplayName("TC-SAL-27 SalesInput parses money, percentages, and product:qty:price lines")
    void parsesValidInputs() {
        assertEquals(Money.of("1850.00"), SalesInput.money("RM 1,850.00"));
        assertEquals(new BigDecimal("12.5"), SalesInput.percent("12.5%"));
        assertEquals(BigDecimal.ZERO, SalesInput.percent(""));
        OrderLine line = SalesInput.orderLine("P-004:6:420.00");
        assertEquals("P-004", line.productId());
        assertEquals(6, line.qty());
        assertEquals(Money.of("420.00"), line.unitPrice());
    }

    @Test
    @DisplayName("TC-SAL-28 SalesInput rejects malformed amounts, lines, and percentages")
    void rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> SalesInput.money("abc"));
        assertThrows(IllegalArgumentException.class, () -> SalesInput.money("10.123"));
        assertThrows(IllegalArgumentException.class, () -> SalesInput.positiveMoney("0"));
        assertThrows(IllegalArgumentException.class, () -> SalesInput.orderLine("P-004:6"));
        assertThrows(IllegalArgumentException.class, () -> SalesInput.percent("ten"));
    }

    @Test
    @DisplayName("TC-SAL-29 SalesView renders orders, credit checks, and pending discounts cleanly")
    void rendersViews() {
        String ordersTable = SalesView.orders(SalesSeedData.orders(), SalesSeedData.customers());
        assertTrue(ordersTable.contains("SO-001"));
        assertTrue(ordersTable.contains("SO-006"));
        assertTrue(ordersTable.contains("PENDING_APPROVAL"));

        Customer c = SalesSeedData.customers().get(0);
        CreditCheckResult check = CreditCheckResult.evaluate(c, Money.of("2000.00"), Money.of("9000.00"));
        String creditView = SalesView.creditCheck("SO-005", check);
        assertTrue(creditView.contains("EXCEEDED by RM 1,000.00"));
    }
}
