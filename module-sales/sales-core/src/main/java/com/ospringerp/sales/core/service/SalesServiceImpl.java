package com.ospringerp.sales.core.service;

import com.ospringerp.common.IdGenerator;
import com.ospringerp.common.Money;
import com.ospringerp.inventory.api.DeliveryLine;
import com.ospringerp.inventory.api.DeliveryOrder;
import com.ospringerp.inventory.api.DeliveryStatus;
import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.inventory.api.Product;
import com.ospringerp.inventory.api.ProductNotFoundException;
import com.ospringerp.invoicing.api.Invoice;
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
import com.ospringerp.sales.api.SalesService;
import com.ospringerp.sales.core.repository.CustomerRepository;
import com.ospringerp.sales.core.repository.SalesOrderRepository;
import com.ospringerp.sales.core.repository.SalesReturnRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Sales Order Management business logic. Plain Java (no Spring or OSGi imports):
 * repositories and other modules' APIs ({@link InventoryService}, {@link InvoicingService}) arrive
 * through the constructor, so both Spring Boot and OSGi reuse this class unchanged.
 */
public class SalesServiceImpl implements SalesService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final SalesOrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final SalesReturnRepository returnRepository;
    private final InventoryService inventoryService;
    private final InvoicingService invoicingService;
    private final Clock clock;

    private final IdGenerator orderIds;
    private final IdGenerator customerIds;
    private final IdGenerator returnIds;

    public SalesServiceImpl(SalesOrderRepository orderRepository, CustomerRepository customerRepository,
                            SalesReturnRepository returnRepository,
                            InventoryService inventoryService, InvoicingService invoicingService) {
        this(orderRepository, customerRepository, returnRepository, inventoryService, invoicingService,
                Clock.systemDefaultZone());
    }

    /** For unit tests: a fixed clock makes order and return dates deterministic. */
    public SalesServiceImpl(SalesOrderRepository orderRepository, CustomerRepository customerRepository,
                            SalesReturnRepository returnRepository,
                            InventoryService inventoryService, InvoicingService invoicingService, Clock clock) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository");
        this.customerRepository = Objects.requireNonNull(customerRepository, "customerRepository");
        this.returnRepository = Objects.requireNonNull(returnRepository, "returnRepository");
        this.inventoryService = Objects.requireNonNull(inventoryService, "inventoryService");
        this.invoicingService = Objects.requireNonNull(invoicingService, "invoicingService");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.orderIds = new IdGenerator("SO", maxNumericId(orderRepository.findAll().stream()
                .map(SalesOrder::id).toList(), "SO-"));
        this.customerIds = new IdGenerator("C", maxNumericId(customerRepository.findAll().stream()
                .map(Customer::id).toList(), "C-"));
        this.returnIds = new IdGenerator("RET", maxNumericId(returnRepository.findAll().stream()
                .map(SalesReturn::id).toList(), "RET-"));
    }

    // ------------------------------------------------------------------ UC-SAL-01: Quotations, orders & customers

    @Override
    public List<SalesOrder> listOrders() {
        return orderRepository.findAll();
    }

    @Override
    public Optional<SalesOrder> findOrder(String orderId) {
        return orderRepository.findById(orderId);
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
    public synchronized Customer addCustomer(String name, Money creditLimit) {
        String trimmedName = requireText(name, "Customer name");
        Objects.requireNonNull(creditLimit, "creditLimit");
        if (creditLimit.isNegative()) {
            throw new IllegalArgumentException("Credit limit cannot be negative (was " + creditLimit + ")");
        }
        Customer customer = new Customer(customerIds.next(), trimmedName, creditLimit);
        return customerRepository.save(customer);
    }

    @Override
    public synchronized SalesOrder createQuotation(String customerId, List<OrderLine> lines,
                                                   BigDecimal discountPercent) {
        requireCustomer(customerId);
        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("A quotation needs at least one product line");
        }
        BigDecimal normalizedDiscount = validateDiscount(discountPercent);

        Set<String> seenProducts = new HashSet<>();
        for (OrderLine line : lines) {
            Objects.requireNonNull(line, "line");
            if (!seenProducts.add(line.productId())) {
                throw new IllegalArgumentException("Duplicate product on quotation: " + line.productId());
            }
            requireProduct(line.productId());
        }

        DiscountApprovalStatus approvalStatus = initialDiscountStatus(normalizedDiscount);
        SalesOrder quotation = new SalesOrder(
                orderIds.next(), customerId, LocalDate.now(clock), OrderStatus.QUOTATION, lines,
                normalizedDiscount, approvalStatus, null, null, null);
        return orderRepository.save(quotation);
    }

    @Override
    public synchronized SalesOrder updateQuotationLine(String orderId, String productId, int qty, Money unitPrice) {
        SalesOrder order = requireOrder(orderId);
        if (order.status() != OrderStatus.QUOTATION) {
            throw new IllegalStateException(order.id() + " is " + order.status()
                    + ": only QUOTATION orders can be edited");
        }
        String trimmedProductId = requireText(productId, "Product id");
        if (qty < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative (was " + qty + ")");
        }

        List<OrderLine> updatedLines = new ArrayList<>(order.lines());
        int existingIndex = findLineIndex(updatedLines, trimmedProductId);

        if (qty == 0) {
            if (existingIndex < 0) {
                throw new IllegalArgumentException("Product " + trimmedProductId + " is not on " + order.id());
            }
            if (updatedLines.size() == 1) {
                throw new IllegalArgumentException("Cannot remove the last line from " + order.id());
            }
            updatedLines.remove(existingIndex);
        } else if (existingIndex >= 0) {
            Money effectivePrice = unitPrice != null ? unitPrice : updatedLines.get(existingIndex).unitPrice();
            updatedLines.set(existingIndex, new OrderLine(trimmedProductId, qty, effectivePrice));
        } else {
            requireProduct(trimmedProductId);
            if (unitPrice == null) {
                throw new IllegalArgumentException("Unit price is required when adding a new product line");
            }
            updatedLines.add(new OrderLine(trimmedProductId, qty, unitPrice));
        }

        return orderRepository.save(order.withLines(updatedLines));
    }

    @Override
    public synchronized void deleteQuotation(String orderId) {
        SalesOrder order = requireOrder(orderId);
        if (order.status() != OrderStatus.QUOTATION) {
            throw new IllegalStateException(order.id() + " is " + order.status()
                    + ": only QUOTATION orders can be deleted");
        }
        orderRepository.deleteById(order.id());
    }

    @Override
    public synchronized SalesOrder cancelOrder(String orderId) {
        SalesOrder order = requireOrder(orderId);
        if (order.status() != OrderStatus.QUOTATION && order.status() != OrderStatus.CONFIRMED) {
            throw new IllegalStateException(order.id() + " is " + order.status()
                    + ": only QUOTATION or CONFIRMED orders can be cancelled");
        }

        if (order.status() == OrderStatus.CONFIRMED && order.deliveryOrderId() != null) {
            Optional<DeliveryOrder> delivery = inventoryService.findDeliveryOrder(order.deliveryOrderId());
            if (delivery.isPresent()) {
                for (DeliveryLine line : delivery.get().lines()) {
                    if (line.qtyReserved() > 0) {
                        inventoryService.releaseReservation(line.productId(), line.qtyReserved());
                    }
                }
            }
        }
        return orderRepository.save(order.withStatus(OrderStatus.CANCELLED));
    }

    @Override
    public FulfilmentCheck canFulfil(String productId, int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0 (was " + qty + ")");
        }
        Product product = requireProduct(productId);
        return new FulfilmentCheck(product.id(), product.name(), qty, product.available());
    }

    // ------------------------------------------------------------------ UC-SAL-02 & UC-SAL-03: Confirm & credit check

    @Override
    public CreditCheckResult checkCreditLimit(String orderId) {
        SalesOrder order = requireOrder(orderId);
        Customer customer = requireCustomer(order.customerId());
        Money outstanding = invoicingService.outstandingAmount(customer.id());
        return CreditCheckResult.evaluate(customer, outstanding, order.total());
    }

    @Override
    public synchronized ConfirmationResult confirmOrder(String orderId) {
        SalesOrder order = requireOrder(orderId);
        if (order.status() != OrderStatus.QUOTATION) {
            throw new IllegalStateException(order.id() + " is " + order.status()
                    + ": only QUOTATION orders can be confirmed");
        }
        if (order.discountStatus() == DiscountApprovalStatus.PENDING_APPROVAL) {
            throw new DiscountApprovalRequiredException(order.id(), order.discountStatus(),
                    order.id() + " has a " + order.discountPercent() + "% discount above the "
                            + DISCOUNT_APPROVAL_THRESHOLD + "% threshold awaiting manager approval");
        }
        if (order.discountStatus() == DiscountApprovalStatus.REJECTED) {
            throw new DiscountApprovalRequiredException(order.id(), order.discountStatus(),
                    order.id() + "'s discount was rejected: reduce or revise the discount before confirming");
        }

        CreditCheckResult creditCheck = checkCreditLimit(order.id());
        if (!creditCheck.withinLimit()) {
            throw new CreditLimitExceededException(creditCheck);
        }

        List<DeliveryLine> deliveryLines = order.lines().stream()
                .map(line -> DeliveryLine.of(line.productId(), line.qty()))
                .toList();
        DeliveryOrder deliveryOrder = inventoryService.createDeliveryOrder(
                order.id(), order.customerId(), deliveryLines);

        SalesOrder confirmed = orderRepository.save(order.withConfirmation(deliveryOrder.id()));
        return new ConfirmationResult(confirmed, deliveryOrder, creditCheck);
    }

    // ------------------------------------------------------------------ UC-SAL-04: Invoice sales order

    @Override
    public synchronized Invoice invoiceOrder(String orderId) {
        SalesOrder order = requireOrder(orderId);
        if (order.status() != OrderStatus.CONFIRMED && order.status() != OrderStatus.DELIVERED) {
            throw new IllegalStateException(order.id() + " is " + order.status()
                    + ": only CONFIRMED or DELIVERED orders can be invoiced");
        }
        Optional<Invoice> existing = invoicingService.findInvoiceBySource(order.id());
        if (existing.isPresent()) {
            throw new IllegalStateException(order.id() + " already has active invoice " + existing.get().id());
        }

        Customer customer = requireCustomer(order.customerId());
        Invoice invoice = invoicingService.createCustomerInvoice(
                order.id(), customer.id(), customer.name(), order.total());
        orderRepository.save(order.withStatus(OrderStatus.INVOICED));
        return invoice;
    }

    // ------------------------------------------------------------------ UC-SAL-05: Discount approvals

    @Override
    public synchronized SalesOrder applyDiscount(String orderId, BigDecimal discountPercent) {
        SalesOrder order = requireOrder(orderId);
        if (order.status() != OrderStatus.QUOTATION) {
            throw new IllegalStateException(order.id() + " is " + order.status()
                    + ": discounts can only be changed on QUOTATION orders");
        }
        BigDecimal normalized = validateDiscount(discountPercent);
        DiscountApprovalStatus newStatus = initialDiscountStatus(normalized);
        return orderRepository.save(order.withDiscount(normalized, newStatus, null, null));
    }

    @Override
    public List<SalesOrder> listPendingDiscountApprovals() {
        return orderRepository.findAll().stream()
                .filter(o -> o.status() == OrderStatus.QUOTATION
                        && o.discountStatus() == DiscountApprovalStatus.PENDING_APPROVAL)
                .toList();
    }

    @Override
    public synchronized SalesOrder approveDiscount(String orderId, String approverName, String note) {
        SalesOrder order = requireOrder(orderId);
        requirePendingDiscount(order);
        String approver = requireText(approverName, "Approver name");
        String cleanedNote = (note == null || note.isBlank()) ? "Approved" : note.trim();
        return orderRepository.save(order.withDiscount(
                order.discountPercent(), DiscountApprovalStatus.APPROVED, approver, cleanedNote));
    }

    @Override
    public synchronized SalesOrder rejectDiscount(String orderId, String approverName, String reason) {
        SalesOrder order = requireOrder(orderId);
        requirePendingDiscount(order);
        String approver = requireText(approverName, "Approver name");
        String cleanedReason = requireText(reason, "Rejection reason");
        return orderRepository.save(order.withDiscount(
                order.discountPercent(), DiscountApprovalStatus.REJECTED, approver, cleanedReason));
    }

    // ------------------------------------------------------------------ UC-SAL-06: Sales returns

    @Override
    public synchronized SalesReturn processReturn(String orderId, String productId, int qty, String reason) {
        SalesOrder order = requireOrder(orderId);
        if (order.status() != OrderStatus.DELIVERED && order.status() != OrderStatus.INVOICED) {
            throw new IllegalStateException(order.id() + " is " + order.status()
                    + ": returns can only be processed for DELIVERED or INVOICED orders");
        }
        if (order.deliveryOrderId() != null) {
            DeliveryOrder delivery = inventoryService.findDeliveryOrder(order.deliveryOrderId())
                    .orElseThrow(() -> new IllegalStateException(
                            "Delivery order " + order.deliveryOrderId() + " for " + order.id()
                                    + " was not found: goods have not been delivered yet"));
            if (delivery.status() != DeliveryStatus.DELIVERED) {
                throw new IllegalStateException(order.id() + " cannot be returned because delivery order "
                        + delivery.id() + " is " + delivery.status()
                        + " (goods must be DELIVERED first)");
            }
        }
        if (qty <= 0) {
            throw new IllegalArgumentException("Return quantity must be greater than 0 (was " + qty + ")");
        }
        String trimmedProductId = requireText(productId, "Product id");
        String trimmedReason = requireText(reason, "Return reason");

        OrderLine orderLine = order.lines().stream()
                .filter(line -> line.productId().equals(trimmedProductId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Product " + trimmedProductId + " is not on " + order.id()));

        int alreadyReturned = returnRepository.findByOrderId(order.id()).stream()
                .filter(r -> r.productId().equals(trimmedProductId))
                .mapToInt(SalesReturn::qtyReturned)
                .sum();
        int remainingReturnable = orderLine.qty() - alreadyReturned;
        if (qty > remainingReturnable) {
            throw new IllegalArgumentException("Cannot return " + qty + " of " + trimmedProductId
                    + " on " + order.id() + ": only " + remainingReturnable + " remaining returnable");
        }

        // Reverse stock into Inventory first; if Inventory rejects it, nothing is saved.
        inventoryService.receiveStock(trimmedProductId, qty, order.id());

        Money refundAmount = calculateRefund(orderLine.unitPrice(), qty, order.discountPercent());
        SalesReturn salesReturn = new SalesReturn(
                returnIds.next(), order.id(), order.customerId(), trimmedProductId,
                qty, refundAmount, trimmedReason, LocalDate.now(clock));
        return returnRepository.save(salesReturn);
    }

    @Override
    public List<SalesReturn> listReturns() {
        return returnRepository.findAll();
    }

    @Override
    public List<SalesReturn> listReturnsForOrder(String orderId) {
        requireOrder(orderId);
        return returnRepository.findByOrderId(orderId);
    }

    // ------------------------------------------------------------------ Helpers

    private SalesOrder requireOrder(String orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new SalesOrderNotFoundException(orderId));
    }

    private Customer requireCustomer(String customerId) {
        return customerRepository.findById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));
    }

    private Product requireProduct(String productId) {
        return inventoryService.findProduct(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
    }

    private static void requirePendingDiscount(SalesOrder order) {
        if (order.status() != OrderStatus.QUOTATION) {
            throw new IllegalStateException(order.id() + " is " + order.status()
                    + ": discount decisions apply only to QUOTATION orders");
        }
        if (order.discountStatus() != DiscountApprovalStatus.PENDING_APPROVAL) {
            throw new IllegalStateException(order.id() + " has no discount pending approval (status: "
                    + order.discountStatus() + ")");
        }
    }

    private static BigDecimal validateDiscount(BigDecimal discountPercent) {
        BigDecimal value = discountPercent == null ? BigDecimal.ZERO : discountPercent;
        if (value.scale() > 2) {
            throw new IllegalArgumentException("Discount percentage allows at most 2 decimal places: " + value);
        }
        if (value.signum() < 0 || value.compareTo(MAX_DISCOUNT_PERCENT) > 0) {
            throw new IllegalArgumentException("Discount must be between 0% and "
                    + MAX_DISCOUNT_PERCENT + "% (was " + value + "%)");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static DiscountApprovalStatus initialDiscountStatus(BigDecimal discountPercent) {
        if (discountPercent.signum() == 0) {
            return DiscountApprovalStatus.NOT_REQUIRED;
        }
        if (discountPercent.compareTo(DISCOUNT_APPROVAL_THRESHOLD) <= 0) {
            return DiscountApprovalStatus.AUTO_APPROVED;
        }
        return DiscountApprovalStatus.PENDING_APPROVAL;
    }

    private static Money calculateRefund(Money unitPrice, int qty, BigDecimal discountPercent) {
        Money gross = unitPrice.times(qty);
        if (discountPercent.signum() == 0) {
            return gross;
        }
        BigDecimal discountShare = gross.amount().multiply(discountPercent)
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
        return gross.minus(new Money(discountShare));
    }

    private static int findLineIndex(List<OrderLine> lines, String productId) {
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).productId().equals(productId)) {
                return i;
            }
        }
        return -1;
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }

    private static int maxNumericId(List<String> ids, String prefix) {
        int max = 0;
        for (String id : ids) {
            if (id != null && id.startsWith(prefix)) {
                try {
                    max = Math.max(max, Integer.parseInt(id.substring(prefix.length())));
                } catch (NumberFormatException ignored) {
                    // ignore non-numeric suffixes
                }
            }
        }
        return max;
    }
}
