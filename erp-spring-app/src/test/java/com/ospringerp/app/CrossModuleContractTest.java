package com.ospringerp.app;

import static com.ospringerp.accounting.api.StandardAccounts.ACCOUNTS_RECEIVABLE;
import static com.ospringerp.accounting.api.StandardAccounts.SALES_REVENUE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.accounting.api.JournalEntry;
import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.common.Money;
import com.ospringerp.inventory.api.DeliveryLine;
import com.ospringerp.inventory.api.DeliveryOrder;
import com.ospringerp.inventory.api.DeliveryStatus;
import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.procurement.api.ProcurementService;
import com.ospringerp.procurement.api.Vendor;
import com.ospringerp.sales.api.Customer;
import com.ospringerp.sales.api.SalesService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

/**
 * Calls every frozen cross-module contract (docs/api-contracts.md) through the REAL beans, the way the
 * owners' use cases will. If a provider breaks its contract, this fails before the demo does.
 */
@SpringBootTest(properties = "ospringerp.console.enabled=false")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CrossModuleContractTest {

    @Autowired private InventoryService inventory;
    @Autowired private SalesService sales;
    @Autowired private ProcurementService procurement;
    @Autowired private InvoicingService invoicing;
    @Autowired private AccountingService accounting;

    @Test
    void salesFlow_confirmDeliverInvoicePost() {
        Customer customer = sales.findCustomer("C-002").orElseThrow();
        assertTrue(invoicing.outstandingAmount(customer.id()).compareTo(customer.creditLimit()) < 0, "credit check");

        DeliveryOrder delivery = inventory.createDeliveryOrder("SO-002", customer.id(), List.of(DeliveryLine.of("P-004", 6)));
        assertEquals(DeliveryStatus.READY, delivery.status());

        Invoice invoice = invoicing.createCustomerInvoice("SO-002", customer.id(), customer.name(), Money.of("2520.00"));
        assertEquals(Money.of("2520.00"), invoicing.outstandingAmount("C-002"));
        assertEquals(invoice, invoicing.findInvoiceBySource("SO-002").orElseThrow());

        JournalEntry entry = accounting.postJournalEntry(invoice.id(), LocalDate.of(2026, 12, 14), "Invoice validated",
                List.of(JournalLine.debit(ACCOUNTS_RECEIVABLE, invoice.amount()), JournalLine.credit(SALES_REVENUE, invoice.amount())));
        assertEquals(invoice.id(), entry.sourceDocumentId());
    }

    @Test
    void procurementFlow_receiveGoodsAndBill() {
        assertTrue(inventory.lowStockProducts().stream().anyMatch(p -> p.id().equals("P-002")));
        int before = inventory.findProduct("P-002").orElseThrow().qtyOnHand();
        inventory.receiveStock("P-002", 270, "PO-002");
        assertEquals(before + 270, inventory.findProduct("P-002").orElseThrow().qtyOnHand());

        Vendor vendor = procurement.findVendor("V-002").orElseThrow();
        Invoice bill = invoicing.createVendorBill("PO-002", vendor.id(), vendor.name(), Money.of("1350.00"));
        assertEquals("BILL-002", bill.id());
    }

    @Test
    void salesCancel_releasesReservation() {
        inventory.createDeliveryOrder("SO-002", "C-002", List.of(DeliveryLine.of("P-004", 6)));
        assertEquals(10, inventory.findProduct("P-004").orElseThrow().qtyReserved());
        inventory.releaseReservation("P-004", 6);
        assertEquals(4, inventory.findProduct("P-004").orElseThrow().qtyReserved());
    }
}
