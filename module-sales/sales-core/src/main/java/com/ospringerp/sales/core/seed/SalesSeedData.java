package com.ospringerp.sales.core.seed;

import com.ospringerp.common.Money;
import com.ospringerp.sales.api.Customer;
import com.ospringerp.sales.api.OrderLine;
import com.ospringerp.sales.api.OrderStatus;
import com.ospringerp.sales.api.SalesOrder;
import com.ospringerp.sales.core.repository.CustomerRepository;
import com.ospringerp.sales.core.repository.SalesOrderRepository;
import java.time.LocalDate;
import java.util.List;

/**
 * Demo customers and sales orders (fictional). Ids are shared with other modules' seed data:
 * product ids come from InventorySeedData, customer ids are used by InvoicingSeedData.
 */
public final class SalesSeedData {

    private SalesSeedData() {
    }

    public static List<Customer> customers() {
        return List.of(
                new Customer("C-001", "Kedai Perabot Jaya", Money.of("10000.00")),
                new Customer("C-002", "Syarikat Pejabat Moden", Money.of("20000.00")),
                new Customer("C-003", "Hotel Seri Pantai", Money.of("50000.00")));
    }

    public static List<SalesOrder> orders() {
        return List.of(
                new SalesOrder("SO-001", "C-001", LocalDate.of(2026, 11, 3), OrderStatus.QUOTATION,
                        List.of(new OrderLine("P-005", 2, Money.of("1850.00")))),
                new SalesOrder("SO-002", "C-002", LocalDate.of(2026, 11, 10), OrderStatus.CONFIRMED,
                        List.of(new OrderLine("P-004", 6, Money.of("420.00")))),
                new SalesOrder("SO-003", "C-003", LocalDate.of(2026, 11, 18), OrderStatus.INVOICED,
                        List.of(new OrderLine("P-004", 10, Money.of("399.00")),
                                new OrderLine("P-005", 1, Money.of("1850.00")))),
                new SalesOrder("SO-004", "C-001", LocalDate.of(2026, 10, 20), OrderStatus.INVOICED,
                        List.of(new OrderLine("P-005", 1, Money.of("1850.00")))));
    }

    public static void loadCustomers(CustomerRepository repository) {
        customers().forEach(repository::save);
    }

    public static void loadOrders(SalesOrderRepository repository) {
        orders().forEach(repository::save);
    }

    /** Loads customers and orders. */
    public static void load(SalesOrderRepository orders, CustomerRepository customers) {
        loadCustomers(customers);
        loadOrders(orders);
    }
}
