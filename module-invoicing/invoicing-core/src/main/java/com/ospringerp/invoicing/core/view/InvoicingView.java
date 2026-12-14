package com.ospringerp.invoicing.core.view;

import com.ospringerp.common.ConsoleTable;
import com.ospringerp.invoicing.api.Invoice;
import java.util.List;

/** All Invoicing console output, shared by the Spring menu and the Gogo commands. */
public final class InvoicingView {

    private InvoicingView() {
    }

    public static String list(List<Invoice> items) {
        ConsoleTable table = new ConsoleTable("ID", "Type", "Source", "Partner", "Due Date", "Status", "Amount", "Due");
        for (Invoice e : items) {
            table.addRow(e.id(), e.type(), e.sourceDocumentId(), e.partnerId() + " " + e.partnerName(),
                    e.dueDate(), e.status(), e.amount(), e.amountDue());
        }
        return "Invoices [PLACEHOLDER - owner replaces]\n" + table.render();
    }
}
