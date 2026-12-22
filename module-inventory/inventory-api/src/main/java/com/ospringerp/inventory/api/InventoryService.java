package com.ospringerp.inventory.api;

import java.util.List;
import java.util.Optional;

/**
 * Inventory &amp; Warehouse Management - public service contract.
 * <p>
 * Spring: available as a bean. OSGi: registered in the service registry under this interface.
 * Other modules (Sales, Procurement) depend ONLY on this interface.
 * <p>
 * <b>FROZEN API</b> (see docs/api-contracts.md): methods marked "Contract" are used by other modules
 * and must not change without their agreement. The owner may ADD new methods freely.
 * <p>
 * Owner: Goh Haw Yee. Planned use cases still to add (TODO):
 * <ul>
 *   <li>Manage products, categories and units of measure</li>
 *   <li>Process deliveries with back orders (works on the DeliveryOrders created below)</li>
 *   <li>Adjust stock after stock-take with reason log</li>
 *   <li>View stock movement history per product (use the sourceDocumentId passed to receiveStock)</li>
 * </ul>
 */
public interface InventoryService {

    /** UC: list all products, ordered by id. */
    List<Product> listProducts();

    /** UC: list all categories, ordered by id. */
    List<Category> listCategories();

    /** UC: list all units of measurement, ordered by id. */
    List<UnitOfMeasurement> listUoMs();

    /** UC: view stock movement history, ordered by id. */
    List<StockMovement> viewStockMovementHistory();

    /** UC: view delivery orders. */
    List<DeliveryOrder> listDeliveryOrders();

    /** UC: add a product. */
    Product addProduct(String sku, String name, String category, String uom, int qtyOnHand, int qtyReserved, int minQty, int maxQty);

    /** UC: update a product. */
    Product updateProduct(String id, ProductUpdate updatePayload);

    /** UC: add a category. */
    Category addCategory(String name);

    /** UC: update a category. */
    Category updateCategory(String id, String name);

    /** UC: add a unit of measurement. */
    UnitOfMeasurement addUoM(String name);

    /** UC: update a unit of measurement. */
    UnitOfMeasurement updateUoM(String id, String name);

    /** Contract (Sales, Procurement): finds one product; empty if the id is unknown. */
    Optional<Product> findProduct(String productId);

    /** UC + Contract (Procurement: draft POs for low-stock items): available quantity below minimum. */
    List<Product> lowStockProducts();

    /** UC: adjust stock for a product with a reason. */
    StockMovement adjustStock(String productId, int countedQty, String reason);

    /**
     * UC: reserve stock so it cannot be promised twice.
     *
     * @return the product after the reservation
     * @throws IllegalArgumentException    if qty &lt;= 0
     * @throws ProductNotFoundException    if the product id is unknown
     * @throws InsufficientStockException  if available &lt; qty (nothing is reserved)
     */
    Product reserveStock(String productId, int qty);

    /**
     * Contract (Sales: cancel a confirmed order): gives reserved stock back.
     *
     * @return the product after the release
     * @throws IllegalArgumentException  if qty &lt;= 0 or qty &gt; currently reserved
     * @throws ProductNotFoundException  if the product id is unknown
     */
    Product releaseReservation(String productId, int qty);

    /**
     * Contract (Procurement: goods received for a PO; Sales: goods returned by a customer):
     * on-hand quantity increases.
     *
     * @param sourceDocumentId why stock came in, e.g. "PO-001" or "SO-003" (for movement history)
     * @return the product after receiving
     * @throws IllegalArgumentException  if qty &lt;= 0
     * @throws ProductNotFoundException  if the product id is unknown
     */
    Product receiveStock(String productId, int qty, String sourceDocumentId);

    /**
     * Contract (Sales: "Confirm sales order and generate delivery order").
     * <p>
     * Always creates the delivery order. For each line, as much as is available is reserved
     * immediately; the rest is a back order. Status is {@link DeliveryStatus#READY} when every line
     * is fully reserved, otherwise {@link DeliveryStatus#WAITING}. Shipping and back-order handling
     * are Inventory's own use cases.
     *
     * @param sourceDocumentId the sales order id, e.g. "SO-002"
     * @param customerId       customer to deliver to (Customer is owned by Sales)
     * @param lines            products and quantities ordered (at least one line)
     * @throws IllegalArgumentException  if lines is empty or any qty &lt;= 0
     * @throws ProductNotFoundException  if any product id is unknown (nothing is created)
     */
    DeliveryOrder createDeliveryOrder(String sourceDocumentId, String customerId, List<DeliveryLine> lines);

    /** Contract (Sales): finds a delivery order by its id, e.g. "DO-001". */
    Optional<DeliveryOrder> findDeliveryOrder(String deliveryOrderId);

    List<DeliveryOrder> processBackOrders(String productId);
}
