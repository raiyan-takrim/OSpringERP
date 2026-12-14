package com.ospringerp.sales.core.view;

import com.ospringerp.common.ConsoleTable;
import com.ospringerp.sales.api.Customer;
import com.ospringerp.sales.api.FulfilmentCheck;
import com.ospringerp.sales.api.SalesOrder;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** All Sales console output, shared by the Spring menu and the Gogo commands. */
public final class SalesView {

    private SalesView() {
    }

    public static String orders(List<SalesOrder> orders, List<Customer> customers) {
        Map<String, String> names = customers.stream()
                .collect(Collectors.toMap(Customer::id, Customer::name, (a, b) -> a));
        ConsoleTable table = new ConsoleTable("ID", "Customer", "Date", "Status", "Lines", "Total");
        for (SalesOrder o : orders) {
            String customer = o.customerId() + " " + names.getOrDefault(o.customerId(), "(unknown)");
            table.addRow(o.id(), customer, o.orderDate(), o.status(), o.lines().size(), o.total());
        }
        return "Sales orders\n" + table.render();
    }

    public static String fulfilment(FulfilmentCheck c) {
        String verdict = c.canFulfil()
                ? "CAN fulfil"
                : "CANNOT fulfil (short by " + c.shortBy() + ")";
        return String.format("%s %s: requested %d, available %d -> %s%n",
                c.productId(), c.productName(), c.requested(), c.available(), verdict);
    }

    public static String error(String message) {
        return "ERROR: " + message + System.lineSeparator();
    }
}
