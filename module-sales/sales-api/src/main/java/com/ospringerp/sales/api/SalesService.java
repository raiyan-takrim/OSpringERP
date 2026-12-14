package com.ospringerp.sales.api;

import java.util.List;
import java.util.Optional;

/**
 * Sales Order Management - public service contract.
 * <p>
 * <b>FROZEN API</b> (see docs/api-contracts.md): methods marked "Contract" are used by other modules
 * and must not change without their agreement. The owner may ADD new methods freely.
 * <p>
 * Owner: Abdul Rauf Hazim. Planned use cases still to add (TODO):
 * <ul>
 *   <li>Manage quotations and sales orders (CRUD)</li>
 *   <li>Confirm sales order and generate delivery order (InventoryService.createDeliveryOrder)</li>
 *   <li>Invoice sales order (InvoicingService.createCustomerInvoice / findInvoiceBySource)</li>
 *   <li>Check customer credit limit on confirmation (InvoicingService.outstandingAmount vs Customer.creditLimit)</li>
 *   <li>Approve discounts above threshold</li>
 *   <li>Process sales return with stock reversal (InventoryService.receiveStock; cancel: releaseReservation)</li>
 * </ul>
 * Uses: Inventory, Invoicing (API only, already injected into SalesServiceImpl).
 */
public interface SalesService {

    /** UC: list all sales orders, ordered by id. */
    List<SalesOrder> listOrders();

    /** Lists all customers, ordered by id. */
    List<Customer> listCustomers();

    /**
     * Contract (Invoicing, and any module holding a customer id): finds one customer; empty if the id is unknown.
     */
    Optional<Customer> findCustomer(String customerId);

    /**
     * UC (cross-module example): can {@code qty} units of a product be delivered from stock now?
     * Asks the Inventory module through its API.
     *
     * @throws IllegalArgumentException if qty &lt;= 0
     * @throws com.ospringerp.inventory.api.ProductNotFoundException if the product is unknown
     */
    FulfilmentCheck canFulfil(String productId, int qty);
}
