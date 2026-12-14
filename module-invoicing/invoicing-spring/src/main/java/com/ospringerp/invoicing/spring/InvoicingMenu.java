package com.ospringerp.invoicing.spring;

import com.ospringerp.common.console.ConsoleInput;
import com.ospringerp.common.console.ModuleMenu;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.invoicing.core.view.InvoicingView;
import java.io.PrintStream;
import org.springframework.stereotype.Component;

/** Invoicing sub-menu (PLACEHOLDER - owner replaces), collected automatically by the main menu. */
@Component
public class InvoicingMenu implements ModuleMenu {

    private final InvoicingService service;

    public InvoicingMenu(InvoicingService service) {
        this.service = service;
    }

    @Override
    public int order() {
        return 4;
    }

    @Override
    public String title() {
        return "Invoicing & Payments";
    }

    @Override
    public void open(ConsoleInput in, PrintStream out) {
        while (true) {
            out.println();
            out.println("--- " + title() + " ---");
            out.println("1. List invoices");
            out.println("0. Back");
            Integer choice = in.readInt("Choose: ");
            if (choice == null || choice == 0) {
                return;
            }
            if (choice == 1) {
                out.print(InvoicingView.list(service.listInvoices()));
            } else {
                out.println("Unknown option.");
            }
        }
    }
}
