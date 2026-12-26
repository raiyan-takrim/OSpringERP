package com.ospringerp.sales.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ospringerp.common.Money;
import com.ospringerp.inventory.api.DeliveryLine;
import com.ospringerp.inventory.api.DeliveryOrder;
import com.ospringerp.inventory.api.DeliveryStatus;
import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.inventory.api.Product;
import com.ospringerp.inventory.api.ProductNotFoundException;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.invoicing.api.InvoiceStatus;
import com.ospringerp.invoicing.api.InvoiceType;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.sales.api.ConfirmationResult;
import com.ospringerp.sales.api.CreditCheckResult;
import com.ospringerp.sales.api.CreditLimitExceededException;
import com.ospringerp.sales.api.Customer;
import com.ospringerp.sales.api.CustomerNotFoundException;
import com.ospringerp.sales.api.DiscountApprovalRequiredException;
import com.ospringerp.sales.api.DiscountApprovalStatus;
import com.ospringerp.sales.api.FulfilmentCheck;
import com.ospringerp.sales.api.OrderLine;
import com.ospringerp.sales.api.OrderStatus;
import com.ospringerp.sales.api.SalesOrder;
import com.ospringerp.sales.api.SalesOrderNotFoundException;
import com.ospringerp.sales.api.SalesReturn;
import com.ospringerp.sales.core.repository.InMemoryCustomerRepository;
import com.ospringerp.sales.core.repository.InMemorySalesOrderRepository;
import com.ospringerp.sales.core.repository.InMemorySalesReturnRepository;
import com.ospringerp.sales.core.seed.SalesSeedData;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit tests for {@link SalesServiceImpl} across all 6 Sales use cases.
 * Inventory and Invoicing are replaced by Mockito mocks of their frozen APIs.
 */
@ExtendWith(MockitoExtension.class)
class SalesServiceImplTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 16);

    private static final Product CHAIR = new Product("P-004", "FG-CHR-OFF", "Office Chair",
            "Finished Good", "pcs", 25, 4, 10, 60); // available = 21
    private static final Product TABLE = new Product("P-005", "FG-TBL-DIN", "Dining Table 6-Seat",
            "Finished Good", "pcs", 5, 2, 4, 20); // available = 3

    @Mock
    private InventoryService inventoryService;

    @Mock
    private InvoicingService invoicingService;

    private SalesServiceImpl service;

    @BeforeEach
    void setUp() {
        InMemorySalesOrderRepository orders = new InMemorySalesOrderRepository();
        InMemoryCustomerRepository customers = new InMemoryCustomerRepository();
        InMemorySalesReturnRepository returns = new InMemorySalesReturnRepository();
        SalesSeedData.load(orders, customers);
        Clock fixedClock = Clock.fixed(TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new SalesServiceImpl(orders, customers, returns, inventoryService, invoicingService, fixedClock);
    }

    // ------------------------------------------------------------------ Starter & UC-SAL-01 tests

    @Test
    @DisplayName("TC-SAL-01 list orders returns all seed orders with totals")
    void listOrders() {
        assertEquals(6, service.listOrders().size());
        assertEquals(Money.of("3700.00"), service.listOrders().get(0).total());
        assertEquals(Money.of("3570.00"), service.findOrder("SO-006").orElseThrow().total());
    }

    @Test
    @DisplayName("TC-SAL-02 canFulfil is true when Inventory has enough available stock")
    void canFulfilEnoughStock() {
        when(inventoryService.findProduct("P-005")).thenReturn(Optional.of(TABLE));
        FulfilmentCheck check = service.canFulfil("P-005", 3);
        assertTrue(check.canFulfil());
        verify(inventoryService).findProduct("P-005");
    }

    @Test
    @DisplayName("TC-SAL-03 canFulfil is false and reports shortage when stock is insufficient")
    void canFulfilInsufficient() {
        when(inventoryService.findProduct("P-005")).thenReturn(Optional.of(TABLE));
        FulfilmentCheck check = service.canFulfil("P-005", 4);
        assertFalse(check.canFulfil());
        assertEquals(1, check.shortBy());
    }

    @Test
    @DisplayName("TC-SAL-04 canFulfil rejects unknown product")
    void canFulfilUnknownProduct() {
        when(inventoryService.findProduct("P-999")).thenReturn(Optional.empty());
        assertThrows(ProductNotFoundException.class, () -> service.canFulfil("P-999", 1));
    }

    @Test
    @DisplayName("TC-SAL-05 canFulfil rejects qty <= 0 without calling Inventory")
    void canFulfilRejectsNonPositive() {
        assertThrows(IllegalArgumentException.class, () -> service.canFulfil("P-005", 0));
        verify(inventoryService, never()).findProduct(anyString());
    }

    @Test
    @DisplayName("TC-SAL-06 customers are owned by Sales; every seed order refers to an existing customer")
    void customers() {
        assertEquals(3, service.listCustomers().size());
        assertEquals("Hotel Seri Pantai", service.findCustomer("C-003").orElseThrow().name());
        assertTrue(service.findCustomer("C-999").isEmpty());
        assertTrue(service.listOrders().stream()
                .allMatch(o -> service.findCustomer(o.customerId()).isPresent()));
    }

    @Test
    @DisplayName("TC-SAL-07 addCustomer creates a customer with the next C-nnn id and rejects invalid input")
    void addCustomer() {
        Customer added = service.addCustomer("Perabot Indah Sdn Bhd", Money.of("15000.00"));
        assertEquals("C-004", added.id());
        assertEquals(Money.of("15000.00"), service.findCustomer("C-004").orElseThrow().creditLimit());

        assertThrows(IllegalArgumentException.class, () -> service.addCustomer("   ", Money.of("1000.00")));
        assertThrows(IllegalArgumentException.class, () -> service.addCustomer("Bad Credit", Money.of("-1.00")));
    }

    @Test
    @DisplayName("TC-SAL-08 createQuotation creates a QUOTATION with next id and auto/pending discount status")
    void createQuotation() {
        when(inventoryService.findProduct("P-004")).thenReturn(Optional.of(CHAIR));
        when(inventoryService.findProduct("P-005")).thenReturn(Optional.of(TABLE));

        SalesOrder q = service.createQuotation("C-001",
                List.of(new OrderLine("P-004", 2, Money.of("420.00")),
                        new OrderLine("P-005", 1, Money.of("1850.00"))),
                new BigDecimal("10"));

        assertEquals("SO-007", q.id());
        assertEquals(TODAY, q.orderDate());
        assertEquals(OrderStatus.QUOTATION, q.status());
        assertEquals(DiscountApprovalStatus.AUTO_APPROVED, q.discountStatus());
        assertEquals(Money.of("2690.00"), q.subtotal());
        assertEquals(Money.of("269.00"), q.discountAmount());
        assertEquals(Money.of("2421.00"), q.total());

        SalesOrder pending = service.createQuotation("C-002",
                List.of(new OrderLine("P-004", 5, Money.of("420.00"))),
                new BigDecimal("12.5"));
        assertEquals("SO-008", pending.id());
        assertEquals(DiscountApprovalStatus.PENDING_APPROVAL, pending.discountStatus());
    }

    @Test
    @DisplayName("TC-SAL-09 createQuotation rejects unknown customer, unknown/duplicate products, empty lines, invalid discount")
    void createQuotationInvalid() {
        List<OrderLine> validLine = List.of(new OrderLine("P-004", 1, Money.of("420.00")));

        assertThrows(CustomerNotFoundException.class,
                () -> service.createQuotation("C-999", validLine, BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> service.createQuotation("C-001", List.of(), BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> service.createQuotation("C-001", validLine, new BigDecimal("55")));
        assertThrows(IllegalArgumentException.class,
                () -> service.createQuotation("C-001", validLine, new BigDecimal("-1")));

        when(inventoryService.findProduct("P-999")).thenReturn(Optional.empty());
        assertThrows(ProductNotFoundException.class,
                () -> service.createQuotation("C-001",
                        List.of(new OrderLine("P-999", 1, Money.of("100.00"))), BigDecimal.ZERO));

        when(inventoryService.findProduct("P-004")).thenReturn(Optional.of(CHAIR));
        assertThrows(IllegalArgumentException.class,
                () -> service.createQuotation("C-001",
                        List.of(new OrderLine("P-004", 1, Money.of("420.00")),
                                new OrderLine("P-004", 2, Money.of("420.00"))),
                        BigDecimal.ZERO));
    }

    @Test
    @DisplayName("TC-SAL-10 updateQuotationLine updates quantity/price, adds a line, and removes a line with qty 0")
    void updateQuotationLine() {
        when(inventoryService.findProduct("P-004")).thenReturn(Optional.of(CHAIR));

        // Update existing line keeping unit price
        SalesOrder updated = service.updateQuotationLine("SO-001", "P-005", 3, null);
        assertEquals(Money.of("5550.00"), updated.total());

        // Add new product line
        updated = service.updateQuotationLine("SO-001", "P-004", 2, Money.of("420.00"));
        assertEquals(2, updated.lines().size());
        assertEquals(Money.of("6390.00"), updated.total());

        // Remove line with qty 0
        updated = service.updateQuotationLine("SO-001", "P-004", 0, null);
        assertEquals(1, updated.lines().size());
        assertEquals(Money.of("5550.00"), updated.total());
    }

    @Test
    @DisplayName("TC-SAL-11 updateQuotationLine rejects non-quotation, removing last line, negative qty, missing price")
    void updateQuotationLineInvalid() {
        assertThrows(SalesOrderNotFoundException.class,
                () -> service.updateQuotationLine("SO-999", "P-004", 1, Money.of("420.00")));
        assertThrows(IllegalStateException.class,
                () -> service.updateQuotationLine("SO-002", "P-004", 2, null));
        assertThrows(IllegalArgumentException.class,
                () -> service.updateQuotationLine("SO-001", "P-005", 0, null)); // last line
        assertThrows(IllegalArgumentException.class,
                () -> service.updateQuotationLine("SO-001", "P-005", -1, null));
        assertThrows(IllegalArgumentException.class,
                () -> service.updateQuotationLine("SO-001", "P-004", 0, null)); // not on order

        when(inventoryService.findProduct("P-004")).thenReturn(Optional.of(CHAIR));
        assertThrows(IllegalArgumentException.class,
                () -> service.updateQuotationLine("SO-001", "P-004", 2, null)); // new line needs price
    }

    @Test
    @DisplayName("TC-SAL-12 deleteQuotation removes a QUOTATION and refuses CONFIRMED/INVOICED orders")
    void deleteQuotation() {
        service.deleteQuotation("SO-005");
        assertTrue(service.findOrder("SO-005").isEmpty());

        assertThrows(IllegalStateException.class, () -> service.deleteQuotation("SO-002"));
        assertThrows(IllegalStateException.class, () -> service.deleteQuotation("SO-003"));
        assertThrows(SalesOrderNotFoundException.class, () -> service.deleteQuotation("SO-999"));
    }

    @Test
    @DisplayName("TC-SAL-13 cancelOrder cancels a quotation or confirmed order and releases reserved stock")
    void cancelOrderReleasesReservation() {
        // Cancel quotation: no stock release needed
        SalesOrder cancelledQuote = service.cancelOrder("SO-005");
        assertEquals(OrderStatus.CANCELLED, cancelledQuote.status());
        verify(inventoryService, never()).releaseReservation(anyString(), anyInt());

        // Confirm SO-001 first so it has a linked DeliveryOrder DO-001, then cancel it
        DeliveryOrder delivery = new DeliveryOrder("DO-001", "SO-001", "C-001", DeliveryStatus.READY,
                List.of(new DeliveryLine("P-005", 2, 2)));
        when(invoicingService.outstandingAmount("C-001")).thenReturn(Money.ZERO);
        when(inventoryService.createDeliveryOrder(eq("SO-001"), eq("C-001"), anyList())).thenReturn(delivery);
        when(inventoryService.findDeliveryOrder("DO-001")).thenReturn(Optional.of(delivery));

        service.confirmOrder("SO-001");
        SalesOrder cancelledConfirmed = service.cancelOrder("SO-001");
        assertEquals(OrderStatus.CANCELLED, cancelledConfirmed.status());
        verify(inventoryService).releaseReservation("P-005", 2);

        // Cannot cancel INVOICED or already CANCELLED orders
        assertThrows(IllegalStateException.class, () -> service.cancelOrder("SO-003"));
        assertThrows(IllegalStateException.class, () -> service.cancelOrder("SO-001"));
    }

    // ------------------------------------------------------------------ UC-SAL-02 & UC-SAL-03 tests

    @Test
    @DisplayName("TC-SAL-14 checkCreditLimit reports within-limit and exceeded exposure accurately")
    void checkCreditLimit() {
        when(invoicingService.outstandingAmount("C-001")).thenReturn(Money.of("2000.00"));

        // SO-001 = RM 3,700 -> projected RM 5,700 <= RM 10,000
        CreditCheckResult ok = service.checkCreditLimit("SO-001");
        assertTrue(ok.withinLimit());
        assertEquals(Money.of("5700.00"), ok.projectedTotal());
        assertEquals(Money.ZERO, ok.exceededBy());

        // SO-005 = RM 11,100 -> projected RM 13,100 > RM 10,000 (exceeded by RM 3,100)
        CreditCheckResult exceeded = service.checkCreditLimit("SO-005");
        assertFalse(exceeded.withinLimit());
        assertEquals(Money.of("13100.00"), exceeded.projectedTotal());
        assertEquals(Money.of("3100.00"), exceeded.exceededBy());
    }

    @Test
    @DisplayName("TC-SAL-15 confirmOrder checks credit, creates DeliveryOrder in Inventory, and sets status CONFIRMED")
    void confirmOrderSuccess() {
        when(invoicingService.outstandingAmount("C-001")).thenReturn(Money.of("1000.00"));
        DeliveryOrder delivery = new DeliveryOrder("DO-001", "SO-001", "C-001", DeliveryStatus.READY,
                List.of(new DeliveryLine("P-005", 2, 2)));
        when(inventoryService.createDeliveryOrder("SO-001", "C-001", List.of(DeliveryLine.of("P-005", 2))))
                .thenReturn(delivery);

        ConfirmationResult result = service.confirmOrder("SO-001");
        assertEquals(OrderStatus.CONFIRMED, result.order().status());
        assertEquals("DO-001", result.order().deliveryOrderId());
        assertEquals(DeliveryStatus.READY, result.deliveryOrder().status());
        assertTrue(result.creditCheck().withinLimit());
    }

    @Test
    @DisplayName("TC-SAL-16 confirmOrder blocks confirmation when customer credit limit is exceeded")
    void confirmOrderBlockedByCreditLimit() {
        when(invoicingService.outstandingAmount("C-001")).thenReturn(Money.ZERO);

        CreditLimitExceededException ex = assertThrows(
                CreditLimitExceededException.class, () -> service.confirmOrder("SO-005"));
        assertEquals(Money.of("1100.00"), ex.result().exceededBy());
        assertEquals(OrderStatus.QUOTATION, service.findOrder("SO-005").orElseThrow().status());
        verify(inventoryService, never()).createDeliveryOrder(anyString(), anyString(), anyList());
    }

    @Test
    @DisplayName("TC-SAL-17 confirmOrder blocks confirmation when discount approval is pending or rejected")
    void confirmOrderBlockedByPendingDiscount() {
        assertThrows(DiscountApprovalRequiredException.class, () -> service.confirmOrder("SO-006"));
        verify(inventoryService, never()).createDeliveryOrder(anyString(), anyString(), anyList());

        service.rejectDiscount("SO-006", "Puan Lina", "Margin too low");
        assertThrows(DiscountApprovalRequiredException.class, () -> service.confirmOrder("SO-006"));
    }

    @Test
    @DisplayName("TC-SAL-18 confirmOrder rejects non-quotation orders and leaves order unchanged if Inventory fails")
    void confirmOrderInvalidStatusAndInventoryFailure() {
        assertThrows(IllegalStateException.class, () -> service.confirmOrder("SO-002"));
        assertThrows(SalesOrderNotFoundException.class, () -> service.confirmOrder("SO-999"));

        when(invoicingService.outstandingAmount("C-001")).thenReturn(Money.ZERO);
        when(inventoryService.createDeliveryOrder(anyString(), anyString(), anyList()))
                .thenThrow(new ProductNotFoundException("P-005"));
        assertThrows(ProductNotFoundException.class, () -> service.confirmOrder("SO-001"));
        assertEquals(OrderStatus.QUOTATION, service.findOrder("SO-001").orElseThrow().status());
    }

    // ------------------------------------------------------------------ UC-SAL-04 tests

    @Test
    @DisplayName("TC-SAL-19 invoiceOrder creates a customer invoice via InvoicingService and marks order INVOICED")
    void invoiceOrderSuccess() {
        Invoice expected = new Invoice("INV-003", InvoiceType.CUSTOMER_INVOICE, "SO-002", "C-002",
                "Syarikat Pejabat Moden", TODAY, TODAY.plusDays(30), InvoiceStatus.DRAFT,
                Money.of("2520.00"), Money.ZERO);
        when(invoicingService.findInvoiceBySource("SO-002")).thenReturn(Optional.empty());
        when(invoicingService.createCustomerInvoice("SO-002", "C-002", "Syarikat Pejabat Moden", Money.of("2520.00")))
                .thenReturn(expected);

        Invoice actual = service.invoiceOrder("SO-002");
        assertEquals("INV-003", actual.id());
        assertEquals(OrderStatus.INVOICED, service.findOrder("SO-002").orElseThrow().status());
    }

    @Test
    @DisplayName("TC-SAL-20 invoiceOrder rejects quotations, already-invoiced orders, and duplicate active invoices")
    void invoiceOrderInvalid() {
        assertThrows(IllegalStateException.class, () -> service.invoiceOrder("SO-001")); // QUOTATION
        assertThrows(IllegalStateException.class, () -> service.invoiceOrder("SO-003")); // INVOICED
        assertThrows(SalesOrderNotFoundException.class, () -> service.invoiceOrder("SO-999"));

        Invoice existing = new Invoice("INV-099", InvoiceType.CUSTOMER_INVOICE, "SO-002", "C-002",
                "Syarikat Pejabat Moden", TODAY, TODAY.plusDays(30), InvoiceStatus.OPEN,
                Money.of("2520.00"), Money.ZERO);
        when(invoicingService.findInvoiceBySource("SO-002")).thenReturn(Optional.of(existing));
        assertThrows(IllegalStateException.class, () -> service.invoiceOrder("SO-002"));
        verify(invoicingService, never()).createCustomerInvoice(anyString(), anyString(), anyString(), any());
    }

    // ------------------------------------------------------------------ UC-SAL-05 tests

    @Test
    @DisplayName("TC-SAL-21 applyDiscount auto-approves <= 10% and marks > 10% as PENDING_APPROVAL")
    void applyDiscountThreshold() {
        SalesOrder auto = service.applyDiscount("SO-001", new BigDecimal("10"));
        assertEquals(DiscountApprovalStatus.AUTO_APPROVED, auto.discountStatus());
        assertEquals(Money.of("3330.00"), auto.total());

        SalesOrder pending = service.applyDiscount("SO-001", new BigDecimal("15"));
        assertEquals(DiscountApprovalStatus.PENDING_APPROVAL, pending.discountStatus());
        assertEquals(Money.of("3145.00"), pending.total());
        assertEquals(2, service.listPendingDiscountApprovals().size()); // SO-001 and SO-006

        SalesOrder cleared = service.applyDiscount("SO-001", BigDecimal.ZERO);
        assertEquals(DiscountApprovalStatus.NOT_REQUIRED, cleared.discountStatus());
        assertEquals(Money.of("3700.00"), cleared.total());
    }

    @Test
    @DisplayName("TC-SAL-22 approveDiscount unlocks confirmation for a pending above-threshold quotation")
    void approveDiscountAndConfirm() {
        SalesOrder approved = service.approveDiscount("SO-006", "Puan Lina", "Bulk corporate order");
        assertEquals(DiscountApprovalStatus.APPROVED, approved.discountStatus());
        assertEquals("Puan Lina", approved.discountDecisionBy());
        assertEquals(Money.of("3570.00"), approved.total());

        // Now SO-006 can be confirmed!
        when(invoicingService.outstandingAmount("C-002")).thenReturn(Money.ZERO);
        DeliveryOrder delivery = new DeliveryOrder("DO-001", "SO-006", "C-002", DeliveryStatus.READY,
                List.of(new DeliveryLine("P-004", 10, 10)));
        when(inventoryService.createDeliveryOrder(eq("SO-006"), eq("C-002"), anyList())).thenReturn(delivery);

        ConfirmationResult result = service.confirmOrder("SO-006");
        assertEquals(OrderStatus.CONFIRMED, result.order().status());
        assertEquals(Money.of("3570.00"), result.creditCheck().orderTotal());
    }

    @Test
    @DisplayName("TC-SAL-23 discount validation rejects out-of-range rates, non-quotations, and invalid decisions")
    void discountInvalidCases() {
        assertThrows(IllegalArgumentException.class, () -> service.applyDiscount("SO-001", new BigDecimal("-5")));
        assertThrows(IllegalArgumentException.class, () -> service.applyDiscount("SO-001", new BigDecimal("50.01")));
        assertThrows(IllegalStateException.class, () -> service.applyDiscount("SO-002", new BigDecimal("5")));

        assertThrows(IllegalStateException.class, () -> service.approveDiscount("SO-001", "Manager", "ok"));
        assertThrows(IllegalArgumentException.class, () -> service.approveDiscount("SO-006", "  ", "ok"));
        assertThrows(IllegalArgumentException.class, () -> service.rejectDiscount("SO-006", "Manager", "  "));
    }

    // ------------------------------------------------------------------ UC-SAL-06 tests

    @Test
    @DisplayName("TC-SAL-24 processReturn reverses stock in Inventory, calculates refund, and records RET-001")
    void processReturnSuccess() {
        when(inventoryService.receiveStock("P-004", 2, "SO-003")).thenReturn(CHAIR);

        SalesReturn ret = service.processReturn("SO-003", "P-004", 2, "Scratched armrests");
        assertEquals("RET-001", ret.id());
        assertEquals("SO-003", ret.orderId());
        assertEquals("C-003", ret.customerId());
        assertEquals(2, ret.qtyReturned());
        assertEquals(Money.of("798.00"), ret.refundAmount()); // 2 x RM 399.00
        assertEquals(TODAY, ret.returnDate());

        verify(inventoryService).receiveStock("P-004", 2, "SO-003");
        assertEquals(1, service.listReturns().size());
        assertEquals(1, service.listReturnsForOrder("SO-003").size());
    }

    @Test
    @DisplayName("TC-SAL-25 processReturn applies the order's discount proportionally to refund amounts")
    void processReturnAppliesDiscount() {
        // Approve, confirm, and invoice SO-006 (10 x RM 420.00, 15% discount -> net RM 357.00/chair)
        service.approveDiscount("SO-006", "Puan Lina", "OK");
        when(invoicingService.outstandingAmount("C-002")).thenReturn(Money.ZERO);
        when(inventoryService.createDeliveryOrder(eq("SO-006"), eq("C-002"), anyList()))
                .thenReturn(new DeliveryOrder("DO-001", "SO-006", "C-002", DeliveryStatus.READY,
                        List.of(new DeliveryLine("P-004", 10, 10))));
        service.confirmOrder("SO-006");
        when(invoicingService.findInvoiceBySource("SO-006")).thenReturn(Optional.empty());
        when(invoicingService.createCustomerInvoice(eq("SO-006"), eq("C-002"), anyString(), eq(Money.of("3570.00"))))
                .thenReturn(new Invoice("INV-003", InvoiceType.CUSTOMER_INVOICE, "SO-006", "C-002",
                        "Syarikat Pejabat Moden", TODAY, TODAY.plusDays(30), InvoiceStatus.DRAFT,
                        Money.of("3570.00"), Money.ZERO));
        service.invoiceOrder("SO-006");

        // Inventory ships DO-001 so the goods are DELIVERED before the customer returns 2 units
        when(inventoryService.findDeliveryOrder("DO-001")).thenReturn(Optional.of(
                new DeliveryOrder("DO-001", "SO-006", "C-002", DeliveryStatus.DELIVERED,
                        List.of(new DeliveryLine("P-004", 10, 10)))));
        when(inventoryService.receiveStock("P-004", 2, "SO-006")).thenReturn(CHAIR);
        SalesReturn ret = service.processReturn("SO-006", "P-004", 2, "Wrong colour");
        assertEquals(Money.of("714.00"), ret.refundAmount()); // 2 x 420 = 840 - 15% (126) = 714
    }

    @Test
    @DisplayName("TC-SAL-26 processReturn prevents over-returning across multiple partial returns and rejects invalid cases")
    void processReturnInvalid() {
        // Non-delivered/invoiced orders rejected
        assertThrows(IllegalStateException.class, () -> service.processReturn("SO-001", "P-005", 1, "Changed mind"));
        assertThrows(IllegalStateException.class, () -> service.processReturn("SO-002", "P-004", 1, "Not shipped yet"));
        assertThrows(SalesOrderNotFoundException.class, () -> service.processReturn("SO-999", "P-004", 1, "x"));

        // Invalid qty, blank reason, product not on order
        assertThrows(IllegalArgumentException.class, () -> service.processReturn("SO-003", "P-004", 0, "Damaged"));
        assertThrows(IllegalArgumentException.class, () -> service.processReturn("SO-003", "P-004", 1, "  "));
        assertThrows(IllegalArgumentException.class, () -> service.processReturn("SO-003", "P-001", 1, "Not ordered"));

        // SO-004 has only 1 x P-005: first return succeeds, second return fails
        when(inventoryService.receiveStock("P-005", 1, "SO-004")).thenReturn(TABLE);
        service.processReturn("SO-004", "P-005", 1, "Defective tabletop");
        assertThrows(IllegalArgumentException.class,
                () -> service.processReturn("SO-004", "P-005", 1, "Duplicate return"));
    }

    @Test
    @DisplayName("TC-SAL-30 processReturn refuses returns when linked delivery order is not yet DELIVERED")
    void processReturnRejectedWhenDeliveryNotDelivered() {
        // Confirm SO-001 (creates DO-001 in READY) and invoice it -> INVOICED, but nothing shipped yet
        when(invoicingService.outstandingAmount("C-001")).thenReturn(Money.ZERO);
        DeliveryOrder readyDelivery = new DeliveryOrder("DO-001", "SO-001", "C-001", DeliveryStatus.READY,
                List.of(new DeliveryLine("P-005", 2, 2)));
        when(inventoryService.createDeliveryOrder(eq("SO-001"), eq("C-001"), anyList())).thenReturn(readyDelivery);
        service.confirmOrder("SO-001");

        when(invoicingService.findInvoiceBySource("SO-001")).thenReturn(Optional.empty());
        when(invoicingService.createCustomerInvoice(eq("SO-001"), eq("C-001"), anyString(), eq(Money.of("3700.00"))))
                .thenReturn(new Invoice("INV-003", InvoiceType.CUSTOMER_INVOICE, "SO-001", "C-001",
                        "Kedai Perabot Jaya", TODAY, TODAY.plusDays(30), InvoiceStatus.DRAFT,
                        Money.of("3700.00"), Money.ZERO));
        service.invoiceOrder("SO-001");

        // READY, WAITING, PARTIALLY_DELIVERED, CANCELLED, or missing DO must all refuse the return
        when(inventoryService.findDeliveryOrder("DO-001")).thenReturn(Optional.of(readyDelivery));
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> service.processReturn("SO-001", "P-005", 2, "Never shipped"));
        assertTrue(ex.getMessage().contains("READY"));

        when(inventoryService.findDeliveryOrder("DO-001")).thenReturn(Optional.of(
                new DeliveryOrder("DO-001", "SO-001", "C-001", DeliveryStatus.WAITING,
                        List.of(new DeliveryLine("P-005", 2, 1)))));
        assertThrows(IllegalStateException.class,
                () -> service.processReturn("SO-001", "P-005", 1, "Back-ordered"));

        when(inventoryService.findDeliveryOrder("DO-001")).thenReturn(Optional.empty());
        assertThrows(IllegalStateException.class,
                () -> service.processReturn("SO-001", "P-005", 1, "Missing DO"));

        verify(inventoryService, never()).receiveStock(anyString(), anyInt(), anyString());
    }
}
