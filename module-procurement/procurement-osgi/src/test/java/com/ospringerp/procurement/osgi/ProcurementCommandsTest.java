package com.ospringerp.procurement.osgi;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.inventory.api.Product;
import com.ospringerp.common.Money;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.invoicing.api.InvoiceStatus;
import com.ospringerp.invoicing.api.InvoiceType;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.procurement.core.repository.InMemoryPurchaseOrderRepository;
import com.ospringerp.procurement.core.repository.InMemoryRequisitionRepository;
import com.ospringerp.procurement.core.repository.InMemorySupplierPriceRepository;
import com.ospringerp.procurement.core.repository.InMemoryVendorRepository;
import com.ospringerp.procurement.core.seed.ProcurementSeedData;
import com.ospringerp.procurement.core.service.ProcurementServiceImpl;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Gogo command tests: the REAL ProcurementServiceImpl (seed data, "today" = 2026-12-14) with Inventory and Invoicing
 * mocked. Checks argument handling and that output / errors are the shared ProcurementView text.
 */
@ExtendWith(MockitoExtension.class)
class ProcurementCommandsTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 14);

    @Mock
    private InventoryService inventoryService;
    @Mock
    private InvoicingService invoicingService;

    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private ProcurementCommands commands;

    @BeforeEach
    void setUp() {
        InMemoryPurchaseOrderRepository purchaseOrders = new InMemoryPurchaseOrderRepository();
        InMemoryVendorRepository vendors = new InMemoryVendorRepository();
        InMemoryRequisitionRepository requisitions = new InMemoryRequisitionRepository();
        InMemorySupplierPriceRepository supplierPrices = new InMemorySupplierPriceRepository();
        ProcurementSeedData.load(purchaseOrders, vendors, requisitions, supplierPrices);
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        ProcurementServiceImpl service = new ProcurementServiceImpl(purchaseOrders, vendors, requisitions,
                supplierPrices, inventoryService, invoicingService, clock);
        PrintStream stream = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        commands = new ProcurementCommands(service, () -> stream);

        lenient().when(inventoryService.findProduct("P-001")).thenReturn(Optional.of(
                new Product("P-001", "RM-OAK-2M", "Oak Plank 2m", "Raw Material", "pcs", 120, 10, 40, 200)));
        lenient().when(inventoryService.findProduct("P-002")).thenReturn(Optional.of(
                new Product("P-002", "RM-BRK-STL", "Steel Bracket", "Raw Material", "pcs", 30, 0, 50, 300)));
        lenient().when(inventoryService.findProduct("P-003")).thenReturn(Optional.of(
                new Product("P-003", "RM-SCR-100", "Wood Screw (box 100)", "Consumable", "box", 45, 5, 20, 80)));
    }

    /** Output printed so far, then cleared. */
    private String output() {
        String text = buffer.toString(StandardCharsets.UTF_8);
        buffer.reset();
        return text;
    }

    @Test
    @DisplayName("TC-PRO-36 every registered command name is a public method, and usage lists it")
    void everyFunctionIsACommand() {
        commands.usage();
        String usage = output();
        for (String name : ProcurementCommands.FUNCTIONS) {
            assertTrue(Arrays.stream(ProcurementCommands.class.getMethods()).anyMatch(m -> m.getName().equals(name)),
                    "no public method for procurement:" + name);
            assertTrue(name.equals("usage") || usage.contains("procurement:" + name), "usage misses " + name);
        }
    }

    @Test
    @DisplayName("TC-PRO-37 UC1 commands: create with product/qty pairs, edit, view, delete; same text as Spring")
    void uc1Commands() {
        commands.create("V-001", "P-001", "10", "P-003", "4");
        String created = output();
        assertTrue(created.startsWith("Created PO-007 (DRAFT).\n"));
        assertTrue(created.contains("Total: RM 352.00"));

        commands.edit("PO-007", "P-001", 20);
        assertTrue(output().contains("Total: RM 652.00"));

        commands.view("PO-007");
        assertTrue(output().startsWith("Purchase order PO-007 [DRAFT]"));

        commands.delete("PO-007");
        assertEquals("Deleted PO-007.\n", output());

        commands.cancel("PO-005");
        assertEquals("Cancelled PO-005.\n", output());
    }

    @Test
    @DisplayName("TC-PRO-38 bad input prints ERROR lines (never an exception): odd pairs, non-numeric qty, rule violations")
    void errorsArePrinted() {
        assertDoesNotThrow(() -> commands.create("V-001", "P-001"));
        assertTrue(output().startsWith("ERROR: Give product/quantity pairs"));

        commands.create("V-001", "P-001", "ten");
        assertEquals("ERROR: Quantity must be a whole number: ten\n", output());

        commands.create("V-001", "P-002", "5");
        assertEquals("ERROR: Vendor V-001 does not supply P-002 (see the supplier price list)\n", output());

        commands.view("PO-999");
        assertEquals("ERROR: Unknown purchase order: PO-999\n", output());

        commands.delete("PO-005");
        assertEquals("ERROR: PO-005 is CONFIRMED: only DRAFT purchase orders can be deleted\n", output());
    }

    @Test
    @DisplayName("TC-PRO-39 UC2 commands: confirm, receive a quantity, receive everything; stock goes to Inventory")
    void uc2Commands() {
        commands.confirm("PO-002");
        assertEquals("Confirmed PO-002. Expected delivery: 2026-12-19.\n", output());

        commands.receive("PO-005", "P-004", 8);
        assertTrue(output().startsWith("Goods received; stock updated. PO-005 is now PARTIALLY_RECEIVED.\n"));
        verify(inventoryService).receiveStock("P-004", 8, "PO-005");

        commands.receive("PO-005");
        assertTrue(output().startsWith("Goods received; stock updated. PO-005 is now RECEIVED.\n"));
        verify(inventoryService).receiveStock("P-004", 12, "PO-005");
    }

    @Test
    @DisplayName("TC-PRO-40 UC2 errors are printed: receive on a DRAFT, too many, confirm twice")
    void uc2Errors() {
        commands.receive("PO-002", "P-002", 10);
        String draft = output();
        assertTrue(draft.startsWith("ERROR: PO-002 is DRAFT"));

        commands.receive("PO-005", "P-004", 21);
        assertEquals("ERROR: Only 20 of P-004 still expected on PO-005\n", output());

        commands.confirm("PO-005");
        assertTrue(output().startsWith("ERROR: PO-005 is CONFIRMED"));
        verify(inventoryService, never()).receiveStock("P-004", 21, "PO-005");
        assertFalse(draft.contains("Exception"));
    }

    @Test
    @DisplayName("TC-PRO-41 UC3 command: bill a RECEIVED PO; already-billed PO prints the existing bill id")
    void uc3Commands() {
        Invoice bill = new Invoice("BILL-002", InvoiceType.VENDOR_BILL, "PO-003", "V-001", "Timber Supply Sdn Bhd",
                TODAY, TODAY.plusDays(30), InvoiceStatus.DRAFT, Money.of("3000.00"), Money.ZERO);
        when(invoicingService.findInvoiceBySource("PO-003")).thenReturn(Optional.empty());
        when(invoicingService.createVendorBill("PO-003", "V-001", "Timber Supply Sdn Bhd", Money.of("3000.00")))
                .thenReturn(bill);

        commands.bill("PO-003");
        assertEquals("Created vendor bill BILL-002 in Invoicing. PO-003 is now BILLED.\n"
                + "Vendor bill: BILL-002 [DRAFT] RM 3,000.00, due 2027-01-13, amount due RM 3,000.00\n", output());

        when(invoicingService.findInvoiceBySource("PO-003")).thenReturn(Optional.of(bill));
        commands.bill("PO-003");
        assertEquals("ERROR: PO-003 is already billed: BILL-002\n", output());
    }

    @Test
    @DisplayName("TC-PRO-42 UC4 commands: submit, self-approval refused, approve creates draft PO, reject, list")
    void uc4Commands() {
        lenient().when(inventoryService.findProduct("P-002")).thenReturn(Optional.of(
                new Product("P-002", "RM-BRK-STL", "Steel Bracket", "Raw Material", "pcs", 30, 0, 50, 300)));

        commands.submit("P-002", 100, "Aiman (Warehouse)", "Brackets for new racks");
        assertEquals("Submitted PR-004 for approval.\n", output());

        commands.approve("PR-004", "Aiman (Warehouse)");
        assertEquals("ERROR: You cannot approve or reject your own requisition\n", output());

        commands.approve("PR-004", "Farid (Manager)");
        String approved = output();
        assertTrue(approved.startsWith("Approved PR-004. Draft purchase order PO-007 created.\n"));
        assertTrue(approved.contains("From requisition: PR-004"));

        commands.reject("PR-001", "Farid (Manager)", "No budget this month");
        assertEquals("Rejected PR-001.\n", output());

        commands.requisitions();
        String list = output();
        assertTrue(list.contains("No budget this month"));
        assertTrue(list.contains("PO-007"));
    }

    @Test
    @DisplayName("TC-PRO-43 UC4 errors are printed: unknown product, qty 0, already decided, missing reason")
    void uc4Errors() {
        commands.submit("P-999", 5, "Aiman", "x");
        assertEquals("ERROR: Unknown product: P-999\n", output());

        commands.submit("P-001", 0, "Aiman", "x");
        assertEquals("ERROR: Quantity must be greater than 0\n", output());

        commands.approve("PR-002", "Farid (Manager)");
        assertEquals("ERROR: PR-002 is already APPROVED\n", output());

        commands.reject("PR-001", "Farid (Manager)", " ");
        assertEquals("ERROR: Rejection reason is required\n", output());
    }

    @Test
    @DisplayName("TC-PRO-44 UC5 command: reorder creates a draft PO for P-005, skips P-002; running again creates none")
    void uc5Commands() {
        Product steelBracket = new Product("P-002", "RM-BRK-STL", "Steel Bracket", "Raw Material", "pcs", 30, 0, 50, 300);
        Product diningTable = new Product("P-005", "FG-TBL-DIN", "Dining Table 6-Seat", "Finished Good", "pcs", 5, 2, 4, 20);
        when(inventoryService.lowStockProducts()).thenReturn(List.of(steelBracket, diningTable));
        when(inventoryService.findProduct("P-005")).thenReturn(Optional.of(diningTable));

        commands.reorder();
        String first = output();
        assertTrue(first.startsWith("Created 1 draft purchase order(s):\nPurchase order PO-007 [DRAFT]"));
        assertTrue(first.contains("Total: RM 18,700.00"));
        assertTrue(first.contains("  - P-002 Steel Bracket: already on open purchase order PO-002\n"));

        commands.reorder();
        String second = output();
        assertTrue(second.startsWith("No new purchase orders created.\n"));
        assertTrue(second.contains("P-005 Dining Table 6-Seat: already on open purchase order PO-007"));
    }

    @Test
    @DisplayName("TC-PRO-45 UC6 command: ratings table; V-003 becomes rated after PO-005 is received on time")
    void uc6Commands() {
        commands.ratings();
        String before = output();
        assertTrue(before.startsWith("Vendor performance (on-time delivery)\n"));
        assertTrue(before.contains("| V-001 Timber Supply Sdn Bhd     |            2 |       2 | 100%      | 0.0"));
        assertTrue(before.contains("| V-003 Perabot Nusantara Trading |            0 |       0 | -         | 0.0           |"
                + "                0 | Not rated     |"));

        commands.receive("PO-005");
        output();
        commands.ratings();
        assertTrue(output().contains("| V-003 Perabot Nusantara Trading |            1 |       1 | 100%      | 0.0           |"
                + "                0 | A - Excellent |"));
    }
}
