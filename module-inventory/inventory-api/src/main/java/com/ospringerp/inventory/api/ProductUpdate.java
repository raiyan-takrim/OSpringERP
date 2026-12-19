package com.ospringerp.inventory.api;

import java.util.Optional;

public record ProductUpdate(Optional<String> sku, Optional<String> name, Optional<String> category, Optional<String> uom, Optional<Integer> minQty, Optional<Integer> maxQty) {
}
