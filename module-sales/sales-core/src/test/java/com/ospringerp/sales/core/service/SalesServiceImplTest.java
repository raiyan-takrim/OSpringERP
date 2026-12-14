package com.ospringerp.sales.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;

import com.ospringerp.common.Money;
import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.inventory.api.Product;
import com.ospringerp.inventory.api.ProductNotFoundException;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.sales.api.FulfilmentCheck;
import com.ospringerp.sales.core.repository.InMemoryCustomerRepository;
import com.ospringerp.sales.core.repository.InMemorySalesOrderRepository;
import com.ospringerp.sales.core.seed.SalesSeedData;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Sales is tested in isolation: the Inventory module is replaced by a Mockito mock of its API. */
@ExtendWith(MockitoExtension.class)
class SalesServiceImplTest {

    private static final Product TABLE = new Product("P-005", "FG-TBL-DIN", "Dining Table 6-Seat",
            "Finished Good", "pcs", 5, 2, 4, 20); // available = 3

    @Mock
    private InventoryService inventoryService;

    @Mock
    private InvoicingService invoicingService;

    private SalesServiceImpl service;

    @BeforeEach
    void setUp() {
        InMemorySalesOrderRepository orders = new InMemorySalesOrderRepository();
        InMemoryCustomerRepository customers = new InMemoryCustomerRepository();
        SalesSeedData.load(orders, customers);
        service = new SalesServiceImpl(orders, customers, inventoryService, invoicingService);
    }

    @Test
    @DisplayName("TC-SAL-01 list orders returns seed orders with totals")
    void listOrders() {
        assertEquals(4, service.listOrders().size());
        assertEquals(Money.of("3700.00"), service.listOrders().get(0).total());
    }

    @Test
    @DisplayName("TC-SAL-06 customers are owned by Sales; every seed order refers to an existing customer")
    void customers() {
        assertEquals(3, service.listCustomers().size());
        assertEquals("Hotel Seri Pantai", service.findCustomer("C-003").orElseThrow().name());
        assertTrue(service.findCustomer("C-999").isEmpty());
        assertTrue(service.listOrders().stream()
                .allMatch(o -> service.findCustomer(o.customerId()).isPresent()));
    }

    @Test
    @DisplayName("TC-SAL-02 canFulfil is true when Inventory has enough available stock")
    void canFulfilEnoughStock() {
        when(inventoryService.findProduct("P-005")).thenReturn(Optional.of(TABLE));
        FulfilmentCheck check = service.canFulfil("P-005", 3);
        assertTrue(check.canFulfil());
        verify(inventoryService).findProduct("P-005");
    }

    @Test
    @DisplayName("TC-SAL-03 canFulfil is false and reports shortage when stock is insufficient")
    void canFulfilInsufficient() {
        when(inventoryService.findProduct("P-005")).thenReturn(Optional.of(TABLE));
        FulfilmentCheck check = service.canFulfil("P-005", 4);
        assertFalse(check.canFulfil());
        assertEquals(1, check.shortBy());
    }

    @Test
    @DisplayName("TC-SAL-04 canFulfil rejects unknown product")
    void canFulfilUnknownProduct() {
        when(inventoryService.findProduct("P-999")).thenReturn(Optional.empty());
        assertThrows(ProductNotFoundException.class, () -> service.canFulfil("P-999", 1));
    }

    @Test
    @DisplayName("TC-SAL-05 canFulfil rejects qty <= 0 without calling Inventory")
    void canFulfilRejectsNonPositive() {
        assertThrows(IllegalArgumentException.class, () -> service.canFulfil("P-005", 0));
        verify(inventoryService, never()).findProduct(anyString());
    }
}
