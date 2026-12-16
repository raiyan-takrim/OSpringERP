package com.ospringerp.sales.core.seed;

import com.ospringerp.common.Money;
import com.ospringerp.sales.api.Customer;
import com.ospringerp.sales.api.DiscountApprovalStatus;
import com.ospringerp.sales.api.OrderLine;
import com.ospringerp.sales.api.OrderStatus;
import com.ospringerp.sales.api.SalesOrder;
import com.ospringerp.sales.core.repository.CustomerRepository;
import com.ospringerp.sales.core.repository.SalesOrderRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Demo customers and sales orders (fictional). Ids are shared with other modules' seed data:
 * product ids come from InventorySeedData, customer ids and SO-001..SO-004 are used by InvoicingSeedData
 * and CrossModuleContractTest.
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
                // SO-001: clean quotation within C-001 credit limit; ready to edit, discount, confirm or cancel
                new SalesOrder("SO-001", "C-001", LocalDate.of(2026, 11, 3), OrderStatus.QUOTATION,
                        List.of(new OrderLine("P-005", 2, Money.of("1850.00")))),
                // SO-002: confirmed order ready to invoice (UC-SAL-04)
                new SalesOrder("SO-002", "C-002", LocalDate.of(2026, 11, 10), OrderStatus.CONFIRMED,
                        List.of(new OrderLine("P-004", 6, Money.of("420.00")))),
                // SO-003: invoiced order (matches INV-001); eligible for sales return (UC-SAL-06)
                new SalesOrder("SO-003", "C-003", LocalDate.of(2026, 11, 18), OrderStatus.INVOICED,
                        List.of(new OrderLine("P-004", 10, Money.of("399.00")),
                                new OrderLine("P-005", 1, Money.of("1850.00")))),
                // SO-004: invoiced & paid order (matches INV-002); eligible for sales return (UC-SAL-06)
                new SalesOrder("SO-004", "C-001", LocalDate.of(2026, 10, 20), OrderStatus.INVOICED,
                        List.of(new OrderLine("P-005", 1, Money.of("1850.00")))),
                // SO-005: high-value quotation exceeding C-001's RM 10,000 credit limit (UC-SAL-03 demo)
                new SalesOrder("SO-005", "C-001", LocalDate.of(2026, 12, 1), OrderStatus.QUOTATION,
                        List.of(new OrderLine("P-005", 6, Money.of("1850.00")))),
                // SO-006: quotation with 15% discount awaiting manager approval (UC-SAL-05 demo)
                new SalesOrder("SO-006", "C-002", LocalDate.of(2026, 12, 5), OrderStatus.QUOTATION,
                        List.of(new OrderLine("P-004", 10, Money.of("420.00"))),
                        new BigDecimal("15.00"), DiscountApprovalStatus.PENDING_APPROVAL, null, null, null));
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
