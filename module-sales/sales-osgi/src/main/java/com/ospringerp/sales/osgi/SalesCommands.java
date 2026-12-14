package com.ospringerp.sales.osgi;

import com.ospringerp.sales.api.SalesService;
import com.ospringerp.sales.core.view.SalesView;

/** Gogo commands {@code sales:list} and {@code sales:check <productId> <qty>}. */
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
