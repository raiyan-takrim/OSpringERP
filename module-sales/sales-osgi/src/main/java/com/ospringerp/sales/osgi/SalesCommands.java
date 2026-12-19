package com.ospringerp.sales.osgi;

import com.ospringerp.sales.api.SalesService;
import com.ospringerp.sales.core.view.SalesView;

/**
 * Gogo commands for Sales. So far only {@code sales:list} and {@code sales:check <productId> <qty>}:
 * the full use cases run in the Spring menu.
 * TODO (OSGi stage): add one command per use case, printing the same SalesView output as the Spring menu.
 */
public class SalesCommands {

    private final SalesService service;

    public SalesCommands(SalesService service) {
        this.service = service;
    }

    /** {@code sales:list} */
    public void list() {
        System.out.print(SalesView.orders(service.listOrders(), service.listCustomers()));
    }

    /** {@code sales:check P-005 4} */
    public void check(String productId, int qty) {
        try {
            System.out.print(SalesView.fulfilment(service.canFulfil(productId, qty)));
        } catch (RuntimeException e) {
            System.out.print(SalesView.error(e.getMessage()));
        }
    }
}
