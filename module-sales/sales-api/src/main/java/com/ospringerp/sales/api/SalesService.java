package com.ospringerp.sales.api;

import com.ospringerp.common.Money;
import com.ospringerp.invoicing.api.Invoice;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Sales Order Management - public service contract.
 * <p>
 * <b>FROZEN API</b> (see docs/api-contracts.md): methods marked "Contract" are used by other modules
 * and must not change without their agreement.
 * <p>
 * Owner: Abdul Rauf Hazim. Implemented use cases:
 * <ul>
 *   <li>UC-SAL-01: Manage quotations and sales orders (CRUD + customers + stock fulfilment check)</li>
 *   <li>UC-SAL-02: Confirm sales order and generate delivery order ({@code InventoryService.createDeliveryOrder})</li>
 *   <li>UC-SAL-03: Check customer credit limit on confirmation ({@code InvoicingService.outstandingAmount})</li>
 *   <li>UC-SAL-04: Invoice sales order ({@code InvoicingService.createCustomerInvoice} / {@code findInvoiceBySource})</li>
 *   <li>UC-SAL-05: Approve discounts above threshold ({@link #DISCOUNT_APPROVAL_THRESHOLD}%)</li>
 *   <li>UC-SAL-06: Process sales return with stock reversal ({@code InventoryService.receiveStock})</li>
 * </ul>
 * Uses: Inventory, Invoicing (API only).
 */
public interface SalesService {

    /** Discounts strictly above this percentage require manager approval before order confirmation. */
    BigDecimal DISCOUNT_APPROVAL_THRESHOLD = new BigDecimal("10.00");

    /** Hard ceiling on quotation discounts. */
    BigDecimal MAX_DISCOUNT_PERCENT = new BigDecimal("50.00");

    // ------------------------------------------------------------------ UC-SAL-01: Quotations, orders & customers

    /** UC-SAL-01: list all sales orders, ordered by id. */
    List<SalesOrder> listOrders();

    /** UC-SAL-01: find one sales order by id. */
    Optional<SalesOrder> findOrder(String orderId);

    /** UC-SAL-01: list all customers, ordered by id. */
    List<Customer> listCustomers();

    /**
     * Contract (Invoicing, and any module holding a customer id): finds one customer; empty if the id is unknown.
     */
    Optional<Customer> findCustomer(String customerId);

    /**
     * UC-SAL-01: registers a new customer with the next {@code C-nnn} id.
     *
     * @throws IllegalArgumentException if name is blank or creditLimit is negative
     */
    Customer addCustomer(String name, Money creditLimit);

    /**
     * UC-SAL-01: creates a new {@link OrderStatus#QUOTATION} for an existing customer.
     * Discounts above {@link #DISCOUNT_APPROVAL_THRESHOLD}% start as {@link DiscountApprovalStatus#PENDING_APPROVAL}.
     *
     * @throws CustomerNotFoundException                           if customerId is unknown
     * @throws com.ospringerp.inventory.api.ProductNotFoundException if any productId is unknown in Inventory
     * @throws IllegalArgumentException                            if lines is empty, has duplicate products,
     *                                                             or discount is out of range (0..50%)
     */
    SalesOrder createQuotation(String customerId, List<OrderLine> lines, BigDecimal discountPercent);

    /**
     * UC-SAL-01: adds, updates, or removes a line on a {@link OrderStatus#QUOTATION}.
     * Pass {@code qty == 0} to remove the line (cannot remove the last remaining line).
     *
     * @throws SalesOrderNotFoundException                         if orderId is unknown
     * @throws IllegalStateException                               if the order is not a QUOTATION
     * @throws com.ospringerp.inventory.api.ProductNotFoundException if adding an unknown product
     * @throws IllegalArgumentException                            if qty &lt; 0, removing the last line or an
     *                                                             absent line, or unitPrice is missing/non-positive
     */
    SalesOrder updateQuotationLine(String orderId, String productId, int qty, Money unitPrice);

    /**
     * UC-SAL-01: permanently deletes a {@link OrderStatus#QUOTATION}.
     *
     * @throws SalesOrderNotFoundException if orderId is unknown
     * @throws IllegalStateException       if the order is not a QUOTATION
     */
    void deleteQuotation(String orderId);

    /**
     * UC-SAL-01: cancels a {@link OrderStatus#QUOTATION} or {@link OrderStatus#CONFIRMED} order.
     * If a delivery order was created on confirmation, releases its reserved stock via
     * {@code InventoryService.releaseReservation}.
     *
     * @throws SalesOrderNotFoundException if orderId is unknown
     * @throws IllegalStateException       if the order is DELIVERED, INVOICED or already CANCELLED
     */
    SalesOrder cancelOrder(String orderId);

    /**
     * UC (cross-module example): can {@code qty} units of a product be delivered from stock now?
     * Asks the Inventory module through its API.
     *
     * @throws IllegalArgumentException                            if qty &lt;= 0
     * @throws com.ospringerp.inventory.api.ProductNotFoundException if the product is unknown
     */
    FulfilmentCheck canFulfil(String productId, int qty);

    // ------------------------------------------------------------------ UC-SAL-02 & UC-SAL-03: Confirm & credit check

    /**
     * UC-SAL-03: previews whether the customer's credit limit allows confirming this order.
     *
     * @throws SalesOrderNotFoundException if orderId is unknown
     * @throws CustomerNotFoundException   if the order's customer does not exist
     */
    CreditCheckResult checkCreditLimit(String orderId);

    /**
     * UC-SAL-02 + UC-SAL-03: confirms a {@link OrderStatus#QUOTATION}, verifies discount approval and
     * customer credit limit, and calls {@code InventoryService.createDeliveryOrder} to reserve stock.
     *
     * @throws SalesOrderNotFoundException       if orderId is unknown
     * @throws IllegalStateException             if order is not a QUOTATION
     * @throws DiscountApprovalRequiredException if discount is pending approval or rejected
     * @throws CreditLimitExceededException      if outstanding + order total exceeds customer credit limit
     */
    ConfirmationResult confirmOrder(String orderId);

    // ------------------------------------------------------------------ UC-SAL-04: Invoice sales order

    /**
     * UC-SAL-04: creates a draft customer invoice in Invoicing for a {@link OrderStatus#CONFIRMED}
     * or {@link OrderStatus#DELIVERED} sales order and transitions the order to {@link OrderStatus#INVOICED}.
     *
     * @throws SalesOrderNotFoundException if orderId is unknown
     * @throws IllegalStateException       if the order is not CONFIRMED/DELIVERED or already has an active invoice
     */
    Invoice invoiceOrder(String orderId);

    // ------------------------------------------------------------------ UC-SAL-05: Discount approvals

    /**
     * UC-SAL-05: sets or changes the percentage discount on a {@link OrderStatus#QUOTATION}.
     * Discounts above {@link #DISCOUNT_APPROVAL_THRESHOLD}% require manager approval before confirmation.
     *
     * @throws SalesOrderNotFoundException if orderId is unknown
     * @throws IllegalStateException       if order is not a QUOTATION
     * @throws IllegalArgumentException    if discountPercent &lt; 0 or &gt; {@link #MAX_DISCOUNT_PERCENT}
     */
    SalesOrder applyDiscount(String orderId, BigDecimal discountPercent);

    /** UC-SAL-05: lists all quotations waiting for manager discount approval, ordered by id. */
    List<SalesOrder> listPendingDiscountApprovals();

    /**
     * UC-SAL-05: approves a pending above-threshold discount on a quotation.
     *
     * @throws SalesOrderNotFoundException if orderId is unknown
     * @throws IllegalStateException       if order is not a QUOTATION or discount is not PENDING_APPROVAL
     * @throws IllegalArgumentException    if approverName is blank
     */
    SalesOrder approveDiscount(String orderId, String approverName, String note);

    /**
     * UC-SAL-05: rejects a pending above-threshold discount on a quotation.
     *
     * @throws SalesOrderNotFoundException if orderId is unknown
     * @throws IllegalStateException       if order is not a QUOTATION or discount is not PENDING_APPROVAL
     * @throws IllegalArgumentException    if approverName or reason is blank
     */
    SalesOrder rejectDiscount(String orderId, String approverName, String reason);

    // ------------------------------------------------------------------ UC-SAL-06: Sales returns

    /**
     * UC-SAL-06: processes a customer return against a delivered order ({@link OrderStatus#DELIVERED} or
     * {@link OrderStatus#INVOICED}) and reverses the returned quantity back into Inventory stock
     * via {@code InventoryService.receiveStock}. When the order has a linked delivery order, Inventory must
     * report its status as {@link com.ospringerp.inventory.api.DeliveryStatus#DELIVERED}.
     *
     * @throws SalesOrderNotFoundException if orderId is unknown
     * @throws IllegalStateException       if order is not DELIVERED/INVOICED, or its linked delivery order
     *                                     is not yet DELIVERED
     * @throws IllegalArgumentException    if product is not on the order, qty &lt;= 0, qty exceeds
     *                                     remaining returnable quantity, or reason is blank
     */
    SalesReturn processReturn(String orderId, String productId, int qty, String reason);

    /** UC-SAL-06: lists all processed sales returns, ordered by id. */
    List<SalesReturn> listReturns();

    /** UC-SAL-06: lists all processed sales returns for one order, ordered by id. */
    List<SalesReturn> listReturnsForOrder(String orderId);
}
