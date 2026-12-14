package com.ospringerp.sales.core.service;

import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.inventory.api.Product;
import com.ospringerp.inventory.api.ProductNotFoundException;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.sales.api.Customer;
import com.ospringerp.sales.api.FulfilmentCheck;
import com.ospringerp.sales.api.SalesOrder;
import com.ospringerp.sales.api.SalesService;
import com.ospringerp.sales.core.repository.CustomerRepository;
import com.ospringerp.sales.core.repository.SalesOrderRepository;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Sales business logic. Uses other modules ONLY through their APIs ({@link InventoryService},
 * {@link InvoicingService}), constructor-injected: Spring beans in Runtime 1, OSGi services in Runtime 2.
 */
public class SalesServiceImpl implements SalesService {

    private final SalesOrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final InventoryService inventoryService;
    /** For the owner's use cases: invoice sales order, check credit limit (outstandingAmount). */
    @SuppressWarnings("unused")
    private final InvoicingService invoicingService;

    public SalesServiceImpl(SalesOrderRepository orderRepository, CustomerRepository customerRepository,
                            InventoryService inventoryService, InvoicingService invoicingService) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository");
        this.customerRepository = Objects.requireNonNull(customerRepository, "customerRepository");
        this.inventoryService = Objects.requireNonNull(inventoryService, "inventoryService");
        this.invoicingService = Objects.requireNonNull(invoicingService, "invoicingService");
    }

    @Override
    public List<SalesOrder> listOrders() {
        return orderRepository.findAll();
    }

    @Override
    public List<Customer> listCustomers() {
        return customerRepository.findAll();
    }

    @Override
    public Optional<Customer> findCustomer(String customerId) {
        return customerRepository.findById(customerId);
    }

    @Override
    public FulfilmentCheck canFulfil(String productId, int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0 (was " + qty + ")");
        }
        Product product = inventoryService.findProduct(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
        return new FulfilmentCheck(product.id(), product.name(), qty, product.available());
    }
}
