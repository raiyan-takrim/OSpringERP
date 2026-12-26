package com.ospringerp.inventory.core.service;

import com.ospringerp.common.IdGenerator;
import com.ospringerp.inventory.api.*;
import com.ospringerp.inventory.core.repository.*;

import javax.swing.text.html.Option;
import java.util.*;

/**
 * Inventory business logic. Plain Java: the repositories arrive through the constructor,
 * so Spring ({@code @Bean}) and OSGi ({@code BundleActivator}) can both wire it.
 */
public class InventoryServiceImpl implements InventoryService {

    private final Repository<Product> products;
    private final IdGenerator productIds;
    private final Repository<Category> categories;

    private final IdGenerator categoryIds;
    private final Repository<UnitOfMeasurement> measurements;
    private final IdGenerator measurementIds;
    private final Repository<DeliveryOrder> deliveryOrders;
    private final IdGenerator deliveryOrderIds;
    private final Repository<StockMovement> stockMovements;
    private final IdGenerator stockMovementIds;

    public InventoryServiceImpl(Repository<Product> products, Repository<Category> categories, Repository<UnitOfMeasurement> measurements, Repository<DeliveryOrder> deliveryOrders, Repository<StockMovement> stockMovements) {
        this.products = Objects.requireNonNull(products, "products");
        this.productIds = new IdGenerator("P", products.findAll().size());
        this.categories = Objects.requireNonNull(categories, "categories");
        this.categoryIds = new IdGenerator("CAT", categories.findAll().size());
        this.measurements = Objects.requireNonNull(measurements, "measurements");
        this.measurementIds = new IdGenerator("MEA", measurements.findAll().size());
        this.deliveryOrders = Objects.requireNonNull(deliveryOrders, "deliveryOrders");
        this.deliveryOrderIds = new IdGenerator("DO", deliveryOrders.findAll().size());
        this.stockMovements = Objects.requireNonNull(stockMovements, "stockMovements");
        this.stockMovementIds = new IdGenerator("MOV", stockMovements.findAll().size());
    }

    @Override
    public List<Product> listProducts() {
        return products.findAll();
    }

    @Override
    public List<Category> listCategories() {
        return categories.findAll();
    }

    @Override
    public List<UnitOfMeasurement> listUoMs() {
        return measurements.findAll();
    }

    @Override
    public List<StockMovement> viewStockMovementHistory() {
        return stockMovements.findAll();
    }

    @Override
    public List<DeliveryOrder> listDeliveryOrders() {
        return deliveryOrders.findAll();
    }

    @Override
    public Product addProduct(String sku, String name, String category, String uom, int qtyOnHand, int qtyReserved, int minQty, int maxQty) {
        boolean categoryExists = categories.findAll().stream().anyMatch(cat -> category.equals(cat.name()));
        boolean measurementExists = measurements.findAll().stream().anyMatch(unit -> uom.equals(unit.name()));
        if (categoryExists && measurementExists) {
            Product newProduct = new Product(productIds.next(), sku, name, category, uom, qtyOnHand, qtyReserved, minQty, maxQty);
            return products.save(newProduct);
        } else if (!categoryExists) {
            throw new IllegalArgumentException("Category does not exist");
        } else {
            throw new IllegalArgumentException("Unit of measurement does not exist");
        }
    }

    @Override
    public Product updateProduct(String id, ProductUpdate updatePayload) {
        Optional<Product> currentProduct = products.findById(id);
        if (currentProduct.isEmpty()) {
            throw new IllegalArgumentException("Product does not exist");
        }
        boolean categoryExists = true;
        boolean measurementExists = true;
        if (updatePayload.category().isPresent()) {
            String updatedCategory = updatePayload.category().get();
            categoryExists = categories.findAll().stream().anyMatch(cat -> updatedCategory.equals(cat.name()));
        }
        if (updatePayload.uom().isPresent()) {
            String updatedUom = updatePayload.uom().get();
            measurementExists = measurements.findAll().stream().anyMatch(unit -> updatedUom.equals(unit.name()));
        }
        if (categoryExists && measurementExists) {
            Product updatedProduct = new Product(id,
                    updatePayload.sku().orElse(currentProduct.get().sku()),
                    updatePayload.name().orElse(currentProduct.get().name()),
                    updatePayload.category().orElse(currentProduct.get().category()),
                    updatePayload.uom().orElse(currentProduct.get().uom()),
                    currentProduct.get().qtyOnHand(),
                    currentProduct.get().qtyReserved(),
                    updatePayload.minQty().orElse(currentProduct.get().minQty()),
                    updatePayload.maxQty().orElse(currentProduct.get().maxQty())
            );
            return products.save(updatedProduct);
        } else if (!categoryExists) {
            throw new IllegalArgumentException("Category does not exist");
        } else {
            throw new IllegalArgumentException("Unit of measurement does not exist");
        }
    }

    @Override
    public Category addCategory(String name) {
        boolean categoryExists = categories.findAll().stream().anyMatch(cat -> name.equals(cat.name()));
        if (categoryExists) {
            throw new IllegalArgumentException("Category already exists");
        } else {
            Category newCategory = new Category(categoryIds.next(), name);
            return categories.save(newCategory);
        }
    }

    @Override
    public Category updateCategory(String id, String name) {
        boolean categoryNameExists = categories.findAll().stream().anyMatch(cat -> name.equals(cat.name()));
        if (categoryNameExists) {
            throw new IllegalArgumentException("Category name already exists");
        } else {
            Optional<Category> currentCategory = categories.findById(id);
            if (currentCategory.isPresent()) {
                Category updatedCategory = new Category(id, name);
                categories.save(updatedCategory);
                // Update categories of existing products
                List<Product> productsToUpdate = products.findAll().stream().filter(prod -> currentCategory.get().name().equals(prod.category())).toList();
                for (Product product : productsToUpdate) {
                    ProductUpdate updatedCategoryProduct = new ProductUpdate(Optional.empty(), Optional.empty(), Optional.of(name), Optional.empty(), Optional.empty(), Optional.empty());
                    updateProduct(product.id(), updatedCategoryProduct);
                }
                return updatedCategory;
            } else {
                throw new IllegalArgumentException("Category does not exist");
            }
        }
    }

    @Override
    public UnitOfMeasurement addUoM(String name) {
        boolean measurementExists = measurements.findAll().stream().anyMatch(unit -> name.equals(unit.name()));
        if (measurementExists) {
            throw new IllegalArgumentException("Unit of measurement already exists");
        } else {
            UnitOfMeasurement newMeasurement = new UnitOfMeasurement(measurementIds.next(), name);
            return measurements.save(newMeasurement);
        }
    }

    @Override
    public UnitOfMeasurement updateUoM(String id, String name) {
        boolean measurementNameExists = measurements.findAll().stream().anyMatch(cat -> name.equals(cat.name()));
        if (measurementNameExists) {
            throw new IllegalArgumentException("Measurement name already exists");
        } else {
            Optional<UnitOfMeasurement> currentMeasurement = measurements.findById(id);
            if (currentMeasurement.isPresent()) {
                UnitOfMeasurement updatedMeasurement = new UnitOfMeasurement(id, name);
                measurements.save(updatedMeasurement);
                // Update measurements of existing products
                List<Product> productsToUpdate = products.findAll().stream().filter(prod -> currentMeasurement.get().name().equals(prod.uom())).toList();
                for (Product product : productsToUpdate) {
                    ProductUpdate updatedMeasurementProduct = new ProductUpdate(Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(name), Optional.empty(), Optional.empty());
                    updateProduct(product.id(), updatedMeasurementProduct);
                }
                return updatedMeasurement;
            } else {
                throw new IllegalArgumentException("Unit of measurement does not exist");
            }
        }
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
    public StockMovement adjustStock(String productId, int countedQty, String reason) {
        requirePositive(countedQty);
        Product currentProduct = product(productId);
        reason = "Stock-take: " + reason;
        StockMovement stockMovementRecord = new StockMovement(stockMovementIds.next(), productId, currentProduct.name(), countedQty - currentProduct.qtyOnHand(), "N/A", reason);
        products.save(currentProduct.withQtyOnHand(countedQty));
        processBackOrders(productId);
        return stockMovements.save(stockMovementRecord);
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
        String reason = "Received " + qty + " of stock";
        StockMovement stockMovementRecord = new StockMovement(stockMovementIds.next(), productId, product.name(), qty, sourceDocumentId, reason);
        stockMovements.save(stockMovementRecord);
        products.save(product.withQtyOnHand(product.qtyOnHand() + qty));
        processBackOrders(productId);
        return product(productId);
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

    @Override
    public synchronized List<DeliveryOrder> processBackOrders(String productId) {
        Product productToProcess = product(productId);
        int availableStock = productToProcess.available();
        if (availableStock <= 0) {
            return List.of();
        }
        List<DeliveryOrder> waitingOrders = listDeliveryOrders().stream()
                .filter(order -> order.status() == DeliveryStatus.WAITING)
                .filter(order -> order.lines().stream().anyMatch(line -> line.productId().equals(productId) && line.backOrderQty() > 0))
                .sorted(Comparator.comparing(DeliveryOrder::id)).toList(); //FIFO policy
        List<DeliveryOrder> updatedOrders = new ArrayList<>();

        for (DeliveryOrder order : waitingOrders) {
            if (availableStock <= 0) {
                break;
            }
            List<DeliveryLine> updatedLines = new ArrayList<>();
            boolean orderModified = false;

            for (DeliveryLine line : order.lines()) {
                if (line.productId().equals(productId) && line.backOrderQty() > 0 && availableStock > 0) {
                    int stockToReserve = Math.min(availableStock, line.backOrderQty());
                    reserveStock(productId, stockToReserve);
                    availableStock -= stockToReserve;
                    updatedLines.add(new DeliveryLine(line.productId(), line.qtyOrdered(), line.qtyReserved() + stockToReserve));
                    orderModified = true;
                } else {
                    updatedLines.add(line);
                }
            }

            if (orderModified) {
                boolean linesComplete = updatedLines.stream().allMatch(line -> line.backOrderQty() == 0); //all line orders complete
                DeliveryOrder updatedOrder = new DeliveryOrder(order.id(), order.sourceDocumentId(), order.customerId(), linesComplete ? DeliveryStatus.READY : DeliveryStatus.WAITING, updatedLines);
                updatedOrders.add(deliveryOrders.save(updatedOrder));
            }
        }
        return updatedOrders;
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
