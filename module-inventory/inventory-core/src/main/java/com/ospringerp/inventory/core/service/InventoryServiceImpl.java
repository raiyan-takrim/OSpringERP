package com.ospringerp.inventory.core.service;

import com.ospringerp.common.IdGenerator;
import com.ospringerp.inventory.api.DeliveryLine;
import com.ospringerp.inventory.api.DeliveryOrder;
import com.ospringerp.inventory.api.DeliveryStatus;
import com.ospringerp.inventory.api.InsufficientStockException;
import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.inventory.api.Product;
import com.ospringerp.inventory.api.ProductNotFoundException;
import com.ospringerp.inventory.core.repository.DeliveryOrderRepository;
import com.ospringerp.inventory.core.repository.ProductRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Inventory business logic. Plain Java: the repositories arrive through the constructor,
 * so Spring ({@code @Bean}) and OSGi ({@code BundleActivator}) can both wire it.
 */
public class InventoryServiceImpl implements InventoryService {

    private final ProductRepository products;
    private final DeliveryOrderRepository deliveryOrders;
    private final IdGenerator deliveryOrderIds;

    public InventoryServiceImpl(ProductRepository products, DeliveryOrderRepository deliveryOrders) {
        this.products = Objects.requireNonNull(products, "products");
        this.deliveryOrders = Objects.requireNonNull(deliveryOrders, "deliveryOrders");
        this.deliveryOrderIds = new IdGenerator("DO", deliveryOrders.findAll().size());
    }

    @Override
    public List<Product> listProducts() {
        return products.findAll();
    }

    @Override
    public Optional<Product> findProduct(String productId) {
        return products.findById(productId);
    }

    @Override
    public List<Product> lowStockProducts() {
        return products.findAll().stream().filter(Product::isLowStock).toList();
    }

    @Override
    public synchronized Product reserveStock(String productId, int qty) {
        requirePositive(qty);
        Product product = product(productId);
        if (product.available() < qty) {
            throw new InsufficientStockException(productId, qty, product.available());
        }
        return products.save(product.withQtyReserved(product.qtyReserved() + qty));
    }

    @Override
    public synchronized Product releaseReservation(String productId, int qty) {
        requirePositive(qty);
        Product product = product(productId);
        if (qty > product.qtyReserved()) {
            throw new IllegalArgumentException("Cannot release " + qty + " of " + productId
                    + ": only " + product.qtyReserved() + " reserved");
        }
        return products.save(product.withQtyReserved(product.qtyReserved() - qty));
    }

    @Override
    public synchronized Product receiveStock(String productId, int qty, String sourceDocumentId) {
        requirePositive(qty);
        Product product = product(productId);
        // TODO (owner): record a stock movement (product, +qty, sourceDocumentId) for movement history
        return products.save(product.withQtyOnHand(product.qtyOnHand() + qty));
    }

    @Override
    public synchronized DeliveryOrder createDeliveryOrder(String sourceDocumentId, String customerId,
                                                          List<DeliveryLine> lines) {
        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("A delivery order needs at least one line");
        }
        lines.forEach(line -> product(line.productId())); // validate all first: nothing created on error

        List<DeliveryLine> reservedLines = new ArrayList<>();
        for (DeliveryLine line : lines) {
            int reservable = Math.min(product(line.productId()).available(), line.qtyOrdered());
            if (reservable > 0) {
                reserveStock(line.productId(), reservable);
            }
            reservedLines.add(new DeliveryLine(line.productId(), line.qtyOrdered(), reservable));
        }
        boolean complete = reservedLines.stream().allMatch(line -> line.backOrderQty() == 0);
        DeliveryOrder order = new DeliveryOrder(deliveryOrderIds.next(), sourceDocumentId, customerId,
                complete ? DeliveryStatus.READY : DeliveryStatus.WAITING, reservedLines);
        return deliveryOrders.save(order);
    }

    @Override
    public Optional<DeliveryOrder> findDeliveryOrder(String deliveryOrderId) {
        return deliveryOrders.findById(deliveryOrderId);
    }

    private Product product(String productId) {
        return products.findById(productId).orElseThrow(() -> new ProductNotFoundException(productId));
    }

    private static void requirePositive(int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0 (was " + qty + ")");
        }
    }
}
