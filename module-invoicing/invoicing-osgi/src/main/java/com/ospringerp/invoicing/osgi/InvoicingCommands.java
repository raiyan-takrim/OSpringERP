package com.ospringerp.invoicing.osgi;

import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.invoicing.core.view.InvoicingView;

/** Gogo command {@code invoicing:list} (PLACEHOLDER - owner replaces). */
public class InvoicingCommands {

    private final InvoicingService service;

    public InvoicingCommands(InvoicingService service) {
        this.service = service;
    }

    /** {@code invoicing:list} */
    public void list() {
        System.out.print(InvoicingView.list(service.listInvoices()));
    }
}
