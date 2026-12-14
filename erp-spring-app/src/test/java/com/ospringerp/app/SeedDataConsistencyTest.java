package com.ospringerp.app;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.procurement.api.ProcurementService;
import com.ospringerp.procurement.api.Vendor;
import com.ospringerp.sales.api.Customer;
import com.ospringerp.sales.api.OrderLine;
import com.ospringerp.sales.api.SalesOrder;
import com.ospringerp.sales.api.SalesService;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Every id one module's seed data uses must exist in the OWNING module's seed data:
 * products (Inventory), customers and sales orders (Sales), vendors and purchase orders (Procurement).
 * Fails the build if someone renames or removes an id another module depends on.
 */
@SpringBootTest(properties = "ospringerp.console.enabled=false")
class SeedDataConsistencyTest {

    @Autowired private InventoryService inventory;
    @Autowired private SalesService sales;
    @Autowired private ProcurementService procurement;
    @Autowired private InvoicingService invoicing;

    @Test
    void crossModuleIdsInSeedDataExist() {
        List<String> problems = new ArrayList<>();

        for (SalesOrder order : sales.listOrders()) {
            if (sales.findCustomer(order.customerId()).isEmpty()) {
                problems.add(order.id() + ": unknown customer " + order.customerId());
            }
            for (OrderLine line : order.lines()) {
                if (inventory.findProduct(line.productId()).isEmpty()) {
                    problems.add(order.id() + ": unknown product " + line.productId());
                }
            }
        }
        procurement.listPurchaseOrders().forEach(po -> {
            if (procurement.findVendor(po.vendorId()).isEmpty()) {
                problems.add(po.id() + ": unknown vendor " + po.vendorId());
            }
        });
        for (Invoice invoice : invoicing.listInvoices()) {
            boolean sourceExists = sales.listOrders().stream().anyMatch(o -> o.id().equals(invoice.sourceDocumentId()))
                    || procurement.listPurchaseOrders().stream().anyMatch(po -> po.id().equals(invoice.sourceDocumentId()));
            if (!sourceExists) {
                problems.add(invoice.id() + ": unknown source document " + invoice.sourceDocumentId());
            }
            Optional<String> ownerName = sales.findCustomer(invoice.partnerId()).map(Customer::name)
                    .or(() -> procurement.findVendor(invoice.partnerId()).map(Vendor::name));
            if (ownerName.isEmpty()) {
                problems.add(invoice.id() + ": unknown partner " + invoice.partnerId());
            } else if (!ownerName.get().equals(invoice.partnerName())) {
                problems.add(invoice.id() + ": partner name '" + invoice.partnerName()
                        + "' does not match owner's '" + ownerName.get() + "'");
            }
        }

        assertTrue(problems.isEmpty(), "Seed data out of sync:\n" + String.join("\n", problems));
    }
}
