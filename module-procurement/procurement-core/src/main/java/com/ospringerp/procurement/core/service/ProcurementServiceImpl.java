package com.ospringerp.procurement.core.service;

import com.ospringerp.common.IdGenerator;
import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.inventory.api.Product;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.procurement.api.LowStockReorderResult;
import com.ospringerp.procurement.api.ProcurementService;
import com.ospringerp.procurement.api.PurchaseOrder;
import com.ospringerp.procurement.api.PurchaseOrderItem;
import com.ospringerp.procurement.api.PurchaseOrderLine;
import com.ospringerp.procurement.api.PurchaseOrderStatus;
import com.ospringerp.procurement.api.PurchaseRequisition;
import com.ospringerp.procurement.api.RequisitionStatus;
import com.ospringerp.procurement.api.SupplierPrice;
import com.ospringerp.procurement.api.Vendor;
import com.ospringerp.procurement.api.VendorRating;
import com.ospringerp.procurement.core.repository.PurchaseOrderRepository;
import com.ospringerp.procurement.core.repository.RequisitionRepository;
import com.ospringerp.procurement.core.repository.SupplierPriceRepository;
import com.ospringerp.procurement.core.repository.VendorRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/**
 * Procurement business logic. Plain Java: dependencies arrive through the constructor.
 * Other modules are used ONLY through their APIs ({@link InventoryService}, {@link InvoicingService}).
 */
public class ProcurementServiceImpl implements ProcurementService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final VendorRepository vendorRepository;
    private final RequisitionRepository requisitionRepository;
    private final SupplierPriceRepository supplierPriceRepository;
    private final InventoryService inventoryService;
    private final InvoicingService invoicingService;
    private final Clock clock;
    private final IdGenerator purchaseOrderIds;
    private final IdGenerator requisitionIds;

    public ProcurementServiceImpl(PurchaseOrderRepository purchaseOrderRepository, VendorRepository vendorRepository,
                                  RequisitionRepository requisitionRepository,
                                  SupplierPriceRepository supplierPriceRepository,
                                  InventoryService inventoryService, InvoicingService invoicingService) {
        this(purchaseOrderRepository, vendorRepository, requisitionRepository, supplierPriceRepository,
                inventoryService, invoicingService, Clock.systemDefaultZone());
    }

    /** With an explicit clock, so tests can fix "today". */
    public ProcurementServiceImpl(PurchaseOrderRepository purchaseOrderRepository, VendorRepository vendorRepository,
                                  RequisitionRepository requisitionRepository,
                                  SupplierPriceRepository supplierPriceRepository,
                                  InventoryService inventoryService, InvoicingService invoicingService,
                                  Clock clock) {
        this.purchaseOrderRepository = Objects.requireNonNull(purchaseOrderRepository, "purchaseOrderRepository");
        this.vendorRepository = Objects.requireNonNull(vendorRepository, "vendorRepository");
        this.requisitionRepository = Objects.requireNonNull(requisitionRepository, "requisitionRepository");
        this.supplierPriceRepository = Objects.requireNonNull(supplierPriceRepository, "supplierPriceRepository");
        this.inventoryService = Objects.requireNonNull(inventoryService, "inventoryService");
        this.invoicingService = Objects.requireNonNull(invoicingService, "invoicingService");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.purchaseOrderIds = new IdGenerator("PO",
                lastNumber(purchaseOrderRepository.findAll().stream().map(PurchaseOrder::id).toList()));
        this.requisitionIds = new IdGenerator("PR",
                lastNumber(requisitionRepository.findAll().stream().map(PurchaseRequisition::id).toList()));
    }

    // ---------- UC1 Manage purchase orders ----------

    @Override
    public List<PurchaseOrder> listPurchaseOrders() {
        return purchaseOrderRepository.findAll();
    }

    @Override
    public Optional<PurchaseOrder> findPurchaseOrder(String purchaseOrderId) {
        return purchaseOrderRepository.findById(purchaseOrderId);
    }

    @Override
    public PurchaseOrder createPurchaseOrder(String vendorId, List<PurchaseOrderItem> items) {
        return purchaseOrderRepository.save(newDraftPurchaseOrder(vendorId, items, null));
    }

    @Override
    public PurchaseOrder setLineQuantity(String purchaseOrderId, String productId, int qty) {
        PurchaseOrder po = requirePurchaseOrder(purchaseOrderId);
        requireStatus(po, PurchaseOrderStatus.DRAFT, "edited");
        if (qty < 0) {
            throw new IllegalArgumentException("Quantity must not be negative");
        }
        List<PurchaseOrderItem> items = new ArrayList<>();
        boolean found = false;
        for (PurchaseOrderLine line : po.lines()) {
            if (line.productId().equals(productId)) {
                found = true;
                if (qty > 0) {
                    items.add(new PurchaseOrderItem(productId, qty));
                }
            } else {
                items.add(new PurchaseOrderItem(line.productId(), line.qtyOrdered()));
            }
        }
        if (!found) {
            if (qty == 0) {
                throw new IllegalArgumentException(purchaseOrderId + " has no line for " + productId);
            }
            items.add(new PurchaseOrderItem(productId, qty));
        }
        if (items.isEmpty()) {
            throw new IllegalArgumentException("Cannot remove the last line: delete or cancel the purchase order instead");
        }
        List<PurchaseOrderLine> lines = buildLines(po.vendorId(), items);
        PurchaseOrder updated = new PurchaseOrder(po.id(), po.vendorId(), po.orderDate(),
                po.orderDate().plusDays(longestLeadTime(po.vendorId(), items)), po.status(), lines,
                po.receivedDate(), po.requisitionId());
        return purchaseOrderRepository.save(updated);
    }

    @Override
    public void deletePurchaseOrder(String purchaseOrderId) {
        PurchaseOrder po = requirePurchaseOrder(purchaseOrderId);
        requireStatus(po, PurchaseOrderStatus.DRAFT, "deleted");
        if (po.requisitionId() != null) {
            throw new IllegalStateException(purchaseOrderId + " was created from requisition " + po.requisitionId()
                    + ": cancel it instead, so the requisition keeps its history");
        }
        purchaseOrderRepository.delete(purchaseOrderId);
    }

    @Override
    public PurchaseOrder cancelPurchaseOrder(String purchaseOrderId) {
        PurchaseOrder po = requirePurchaseOrder(purchaseOrderId);
        if (po.status() != PurchaseOrderStatus.DRAFT && po.status() != PurchaseOrderStatus.CONFIRMED) {
            throw new IllegalStateException(purchaseOrderId + " is " + po.status()
                    + ": only DRAFT or CONFIRMED purchase orders can be cancelled");
        }
        return purchaseOrderRepository.save(po.withStatus(PurchaseOrderStatus.CANCELLED));
    }

    // ---------- UC2 Confirm purchase order and receive goods ----------

    @Override
    public PurchaseOrder confirmPurchaseOrder(String purchaseOrderId) {
        PurchaseOrder po = requirePurchaseOrder(purchaseOrderId);
        requireStatus(po, PurchaseOrderStatus.DRAFT, "confirmed");
        // The vendor's lead time starts when the order is sent, so the promised date is counted from today.
        List<PurchaseOrderItem> items = po.lines().stream()
                .map(line -> new PurchaseOrderItem(line.productId(), line.qtyOrdered()))
                .toList();
        LocalDate expected = today().plusDays(longestLeadTime(po.vendorId(), items));
        PurchaseOrder confirmed = new PurchaseOrder(po.id(), po.vendorId(), po.orderDate(), expected,
                PurchaseOrderStatus.CONFIRMED, po.lines(), po.receivedDate(), po.requisitionId());
        return purchaseOrderRepository.save(confirmed);
    }

    @Override
    public PurchaseOrder receiveGoods(String purchaseOrderId, String productId, int qty) {
        PurchaseOrder po = requireReceivable(purchaseOrderId);
        PurchaseOrderLine line = po.lines().stream()
                .filter(l -> l.productId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(purchaseOrderId + " has no line for " + productId));
        if (qty <= 0) {
            throw new IllegalArgumentException("Quantity received must be greater than 0");
        }
        if (qty > line.qtyRemaining()) {
            throw new IllegalArgumentException("Only " + line.qtyRemaining() + " of " + productId
                    + " still expected on " + purchaseOrderId);
        }
        // Stock first: if Inventory refuses, the purchase order stays unchanged.
        inventoryService.receiveStock(productId, qty, purchaseOrderId);
        List<PurchaseOrderLine> lines = po.lines().stream()
                .map(l -> l.productId().equals(productId) ? l.withQtyReceived(l.qtyReceived() + qty) : l)
                .toList();
        return purchaseOrderRepository.save(afterReceipt(po, lines));
    }

    @Override
    public PurchaseOrder receiveAllGoods(String purchaseOrderId) {
        PurchaseOrder po = requireReceivable(purchaseOrderId);
        for (PurchaseOrderLine line : po.lines()) {
            if (line.qtyRemaining() > 0) {
                po = receiveGoods(purchaseOrderId, line.productId(), line.qtyRemaining());
            }
        }
        return po;
    }

    private PurchaseOrder requireReceivable(String purchaseOrderId) {
        PurchaseOrder po = requirePurchaseOrder(purchaseOrderId);
        if (po.status() != PurchaseOrderStatus.CONFIRMED && po.status() != PurchaseOrderStatus.PARTIALLY_RECEIVED) {
            throw new IllegalStateException(purchaseOrderId + " is " + po.status()
                    + ": goods can only be received on CONFIRMED or PARTIALLY_RECEIVED purchase orders");
        }
        return po;
    }

    private PurchaseOrder afterReceipt(PurchaseOrder po, List<PurchaseOrderLine> lines) {
        boolean complete = lines.stream().allMatch(PurchaseOrderLine::isFullyReceived);
        return complete
                ? po.withReceipt(lines, PurchaseOrderStatus.RECEIVED, today())
                : po.withReceipt(lines, PurchaseOrderStatus.PARTIALLY_RECEIVED, null);
    }

    // ---------- UC3 Create vendor bill from purchase order ----------

    @Override
    public Invoice createVendorBill(String purchaseOrderId) {
        PurchaseOrder po = requirePurchaseOrder(purchaseOrderId);
        Optional<Invoice> existing = invoicingService.findInvoiceBySource(purchaseOrderId);
        if (existing.isPresent()) {
            throw new IllegalStateException(purchaseOrderId + " is already billed: " + existing.get().id());
        }
        requireStatus(po, PurchaseOrderStatus.RECEIVED, "billed (receive all goods first)");
        Vendor vendor = vendorRepository.findById(po.vendorId())
                .orElseThrow(() -> new IllegalStateException("Unknown vendor on " + purchaseOrderId));
        // Invoicing first: if it refuses, the purchase order stays RECEIVED.
        Invoice bill = invoicingService.createVendorBill(po.id(), vendor.id(), vendor.name(), po.total());
        purchaseOrderRepository.save(po.withStatus(PurchaseOrderStatus.BILLED));
        return bill;
    }

    @Override
    public Optional<Invoice> findVendorBill(String purchaseOrderId) {
        return invoicingService.findInvoiceBySource(purchaseOrderId);
    }

    // ---------- UC4 Submit and approve purchase requisition ----------

    @Override
    public List<PurchaseRequisition> listRequisitions() {
        return requisitionRepository.findAll();
    }

    @Override
    public Optional<PurchaseRequisition> findRequisition(String requisitionId) {
        return requisitionRepository.findById(requisitionId);
    }

    @Override
    public PurchaseRequisition submitRequisition(String productId, int qty, String requestedBy, String reason) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0");
        }
        if (inventoryService.findProduct(productId).isEmpty()) {
            throw new IllegalArgumentException("Unknown product: " + productId);
        }
        String requester = requireText(requestedBy, "Requester");
        String why = requireText(reason, "Reason");
        PurchaseRequisition requisition = new PurchaseRequisition(requisitionIds.next(), productId, qty, requester,
                why, today(), RequisitionStatus.SUBMITTED, null, null, null);
        return requisitionRepository.save(requisition);
    }

    @Override
    public PurchaseRequisition approveRequisition(String requisitionId, String approvedBy) {
        PurchaseRequisition requisition = requireSubmitted(requisitionId);
        String approver = requireDecider(requisition, approvedBy);
        SupplierPrice best = cheapestSupplier(requisition.productId())
                .orElseThrow(() -> new IllegalStateException("No vendor supplies " + requisition.productId()
                        + ": add it to the supplier price list first"));
        PurchaseOrder po = purchaseOrderRepository.save(newDraftPurchaseOrder(best.vendorId(),
                List.of(new PurchaseOrderItem(requisition.productId(), requisition.qty())), requisition.id()));
        return requisitionRepository.save(decided(requisition, RequisitionStatus.APPROVED, approver,
                "Approved", po.id()));
    }

    @Override
    public PurchaseRequisition rejectRequisition(String requisitionId, String rejectedBy, String reason) {
        PurchaseRequisition requisition = requireSubmitted(requisitionId);
        String rejecter = requireDecider(requisition, rejectedBy);
        String why = requireText(reason, "Rejection reason");
        return requisitionRepository.save(decided(requisition, RequisitionStatus.REJECTED, rejecter, why, null));
    }

    private PurchaseRequisition requireSubmitted(String requisitionId) {
        PurchaseRequisition requisition = requisitionRepository.findById(requisitionId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown requisition: " + requisitionId));
        if (requisition.status() != RequisitionStatus.SUBMITTED) {
            throw new IllegalStateException(requisitionId + " is already " + requisition.status());
        }
        return requisition;
    }

    /** Segregation of duties: nobody approves or rejects their own requisition. */
    private static String requireDecider(PurchaseRequisition requisition, String decidedBy) {
        String decider = requireText(decidedBy, "Approver");
        if (decider.equalsIgnoreCase(requisition.requestedBy().trim())) {
            throw new IllegalArgumentException("You cannot approve or reject your own requisition");
        }
        return decider;
    }

    private static PurchaseRequisition decided(PurchaseRequisition r, RequisitionStatus status, String decidedBy,
                                               String note, String purchaseOrderId) {
        return new PurchaseRequisition(r.id(), r.productId(), r.qty(), r.requestedBy(), r.reason(), r.requestDate(),
                status, decidedBy, note, purchaseOrderId);
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }

    // ---------- UC5 Generate draft purchase orders for low-stock items ----------

    @Override
    public LowStockReorderResult generateLowStockPurchaseOrders() {
        Map<String, String> openOrderByProduct = new HashMap<>();
        for (PurchaseOrder po : purchaseOrderRepository.findAll()) {
            if (po.status().isOpen()) {
                po.lines().forEach(line -> openOrderByProduct.putIfAbsent(line.productId(), po.id()));
            }
        }
        Map<String, List<PurchaseOrderItem>> itemsByVendor = new TreeMap<>();
        List<String> skipped = new ArrayList<>();
        for (Product product : inventoryService.lowStockProducts()) {
            String label = product.id() + " " + product.name();
            int qty = product.maxQty() - product.available();
            Optional<SupplierPrice> supplier = cheapestSupplier(product.id());
            if (openOrderByProduct.containsKey(product.id())) {
                skipped.add(label + ": already on open purchase order " + openOrderByProduct.get(product.id()));
            } else if (qty <= 0) {
                skipped.add(label + ": max level (" + product.maxQty() + ") is not above available ("
                        + product.available() + ")");
            } else if (supplier.isEmpty()) {
                skipped.add(label + ": no vendor supplies it (add it to the supplier price list)");
            } else {
                itemsByVendor.computeIfAbsent(supplier.get().vendorId(), v -> new ArrayList<>())
                        .add(new PurchaseOrderItem(product.id(), qty));
            }
        }
        List<PurchaseOrder> created = new ArrayList<>();
        itemsByVendor.forEach((vendorId, items) ->
                created.add(purchaseOrderRepository.save(newDraftPurchaseOrder(vendorId, items, null))));
        return new LowStockReorderResult(created, skipped);
    }

    /** Cheapest vendor for a product; tie: shorter lead time, then vendor id. */
    private Optional<SupplierPrice> cheapestSupplier(String productId) {
        return supplierPriceRepository.findByProduct(productId).stream()
                .min(Comparator.comparing(SupplierPrice::unitPrice)
                        .thenComparingInt(SupplierPrice::leadTimeDays)
                        .thenComparing(SupplierPrice::vendorId));
    }

    // ---------- UC6 Rate vendor performance by on-time delivery ----------

    @Override
    public List<VendorRating> rateVendors() {
        return vendorRepository.findAll().stream().map(this::rate).toList();
    }

    @Override
    public VendorRating rateVendor(String vendorId) {
        return rate(vendorRepository.findById(vendorId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown vendor: " + vendorId)));
    }

    private VendorRating rate(Vendor vendor) {
        LocalDate today = today();
        List<PurchaseOrder> orders = purchaseOrderRepository.findAll().stream()
                .filter(po -> po.vendorId().equals(vendor.id()))
                .toList();
        List<PurchaseOrder> received = orders.stream().filter(po -> po.receivedDate() != null).toList();
        int onTime = (int) received.stream().filter(PurchaseOrder::isOnTime).count();
        double averageDaysLate = received.stream()
                .mapToLong(po -> Math.max(0, ChronoUnit.DAYS.between(po.expectedDate(), po.receivedDate())))
                .average()
                .orElse(0);
        int overdue = (int) orders.stream()
                .filter(po -> po.status() == PurchaseOrderStatus.CONFIRMED
                        || po.status() == PurchaseOrderStatus.PARTIALLY_RECEIVED)
                .filter(po -> po.expectedDate().isBefore(today))
                .count();
        return new VendorRating(vendor.id(), vendor.name(), received.size(), onTime, averageDaysLate, overdue,
                grade(received.size(), onTime));
    }

    /** Grade from the on-time percentage: A &ge; 90, B &ge; 75, C &ge; 50, else D; "Not rated" without history. */
    static String grade(int receivedOrders, int onTimeOrders) {
        if (receivedOrders == 0) {
            return "Not rated";
        }
        double percent = onTimeOrders * 100.0 / receivedOrders;
        if (percent >= 90) {
            return "A - Excellent";
        } else if (percent >= 75) {
            return "B - Good";
        } else if (percent >= 50) {
            return "C - Fair";
        }
        return "D - Poor";
    }

    // ---------- Vendors and supplier price list ----------

    @Override
    public List<SupplierPrice> listSupplierPrices() {
        return supplierPriceRepository.findAll();
    }

    @Override
    public List<Vendor> listVendors() {
        return vendorRepository.findAll();
    }

    @Override
    public Optional<Vendor> findVendor(String vendorId) {
        return vendorRepository.findById(vendorId);
    }

    // ---------- helpers ----------

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    /** Builds (but does not save) a new DRAFT purchase order dated today. */
    private PurchaseOrder newDraftPurchaseOrder(String vendorId, List<PurchaseOrderItem> items, String requisitionId) {
        if (vendorRepository.findById(vendorId).isEmpty()) {
            throw new IllegalArgumentException("Unknown vendor: " + vendorId);
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("A purchase order needs at least one product");
        }
        List<PurchaseOrderLine> lines = buildLines(vendorId, items);
        LocalDate today = today();
        return new PurchaseOrder(purchaseOrderIds.next(), vendorId, today,
                today.plusDays(longestLeadTime(vendorId, items)), PurchaseOrderStatus.DRAFT, lines, null,
                requisitionId);
    }

    private List<PurchaseOrderLine> buildLines(String vendorId, List<PurchaseOrderItem> items) {
        Set<String> seen = new HashSet<>();
        List<PurchaseOrderLine> lines = new ArrayList<>();
        for (PurchaseOrderItem item : items) {
            if (!seen.add(item.productId())) {
                throw new IllegalArgumentException("Product " + item.productId() + " is listed twice");
            }
            Product product = inventoryService.findProduct(item.productId())
                    .orElseThrow(() -> new IllegalArgumentException("Unknown product: " + item.productId()));
            SupplierPrice price = requirePrice(vendorId, item.productId());
            lines.add(PurchaseOrderLine.of(product.id(), product.name(), item.qty(), price.unitPrice()));
        }
        return lines;
    }

    private int longestLeadTime(String vendorId, List<PurchaseOrderItem> items) {
        return items.stream().mapToInt(item -> requirePrice(vendorId, item.productId()).leadTimeDays()).max().orElse(0);
    }

    private SupplierPrice requirePrice(String vendorId, String productId) {
        return supplierPriceRepository.findByProduct(productId).stream()
                .filter(p -> p.vendorId().equals(vendorId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Vendor " + vendorId + " does not supply " + productId + " (see the supplier price list)"));
    }

    private PurchaseOrder requirePurchaseOrder(String purchaseOrderId) {
        return purchaseOrderRepository.findById(purchaseOrderId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown purchase order: " + purchaseOrderId));
    }

    private static void requireStatus(PurchaseOrder po, PurchaseOrderStatus expected, String action) {
        if (po.status() != expected) {
            throw new IllegalStateException(po.id() + " is " + po.status() + ": only " + expected
                    + " purchase orders can be " + action);
        }
    }

    /** Highest number used in ids like "PO-006" (6), or 0. */
    static int lastNumber(List<String> ids) {
        return ids.stream()
                .map(id -> id.substring(id.lastIndexOf('-') + 1))
                .filter(n -> n.chars().allMatch(Character::isDigit) && !n.isEmpty())
                .mapToInt(Integer::parseInt)
                .max()
                .orElse(0);
    }
}
