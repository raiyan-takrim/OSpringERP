package com.ospringerp.inventory.api;

import java.util.Optional;

public record ProductUpdate(Optional<String> sku, Optional<String> name, Optional<String> category, Optional<String> uom, Optional<Integer> minQty, Optional<Integer> maxQty) {
    public static ProductUpdate forSKU(String sku) {
        return new ProductUpdate(Optional.ofNullable(sku), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
    }

    public static ProductUpdate forName(String name) {
        return new ProductUpdate(Optional.empty(), Optional.ofNullable(name), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
    }

    public static ProductUpdate forCategory(String category) {
        return new ProductUpdate(Optional.empty(), Optional.empty(), Optional.ofNullable(category), Optional.empty(), Optional.empty(), Optional.empty());
    }

    public static ProductUpdate forUoM(String uom) {
        return new ProductUpdate(Optional.empty(), Optional.empty(), Optional.empty(), Optional.ofNullable(uom), Optional.empty(), Optional.empty());
    }

    public static ProductUpdate forMinQty(int minQty) {
        return new ProductUpdate(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(minQty), Optional.empty());
    }

    public static ProductUpdate forMaxQty(int maxQty) {
        return new ProductUpdate(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(maxQty));
    }
}
