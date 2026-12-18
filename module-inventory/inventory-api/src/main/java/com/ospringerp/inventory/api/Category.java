package com.ospringerp.inventory.api;

/**
 * A category of a product.
 *
 * @param id          internal id, e.g. "CAT-001"
 * @param name        category name
 */
public record Category(String id, String name) {

}
