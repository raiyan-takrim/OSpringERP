package com.ospringerp.inventory.api;

public record StockMovement(String id, String productId, String productName, int movedQty, String sourceDocumentId, String reason) {
}
