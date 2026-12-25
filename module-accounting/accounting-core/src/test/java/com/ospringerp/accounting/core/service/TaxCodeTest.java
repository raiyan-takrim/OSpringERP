package com.ospringerp.accounting.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.ospringerp.accounting.api.TaxCalculation;
import com.ospringerp.accounting.api.TaxCode;
import com.ospringerp.common.Money;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UC-ACC-01 Manage taxes. */
class TaxCodeTest {

    private AccountingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = AccountingServiceImplTest.newService();
    }

    @Test
    @DisplayName("TC-ACC-12 seeded SST codes are listed and a new tax code is added in code order")
    void listAndAddTaxCodes() {
        assertEquals(5, service.listTaxCodes().size());
        TaxCode added = service.addTaxCode("ST-10", " Service tax 10% ", new BigDecimal("10"));
        assertEquals("Service tax 10%", added.description());
        assertEquals(new BigDecimal("10.00"), added.ratePercent());
        List<String> codes = service.listTaxCodes().stream().map(TaxCode::code).toList();
        assertEquals(List.of("EXEMPT", "SST-10", "SST-5", "ST-10", "ST-6", "ST-8"), codes);
    }

    @Test
    @DisplayName("TC-ACC-13 add tax code rejects bad or duplicate code, blank description and out-of-range rate")
    void addTaxCodeRejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> service.addTaxCode("sst-6", "Lower case", BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> service.addTaxCode("X", "Too short", BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> service.addTaxCode("SST-10", "Duplicate", BigDecimal.TEN));
        assertThrows(IllegalArgumentException.class, () -> service.addTaxCode("NEW", " ", BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> service.addTaxCode("NEW", "Negative", new BigDecimal("-1")));
        assertThrows(IllegalArgumentException.class, () -> service.addTaxCode("NEW", "Too high", new BigDecimal("100.01")));
        assertThrows(IllegalArgumentException.class, () -> service.addTaxCode("NEW", "3 decimals", new BigDecimal("6.125")));
        assertThrows(IllegalArgumentException.class, () -> service.addTaxCode("NEW", "No rate", null));
    }

    @Test
    @DisplayName("TC-ACC-14 calculate tax rounds half-up to the sen; unknown code or negative amount is rejected")
    void calculateTax() {
        TaxCalculation sst = service.calculateTax("SST-10", Money.of("1250.00"));
        assertEquals(Money.of("125.00"), sst.tax());
        assertEquals(Money.of("1375.00"), sst.gross());

        TaxCalculation service6 = service.calculateTax("ST-6", Money.of("10.25")); // 0.615 -> 0.62
        assertEquals(Money.of("0.62"), service6.tax());
        assertEquals(Money.of("10.87"), service6.gross());

        assertEquals(Money.ZERO, service.calculateTax("EXEMPT", Money.of("500.00")).tax());
        assertThrows(IllegalArgumentException.class, () -> service.calculateTax("GST-6", Money.of("1.00")));
        assertThrows(IllegalArgumentException.class, () -> service.calculateTax("SST-10", Money.of("-1.00")));
    }
}
