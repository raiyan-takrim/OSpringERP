package com.ospringerp.procurement.api;

/**
 * A supplier. <b>Owned by Procurement</b>: this is the ONLY Vendor class in the system.
 * Other modules (e.g. Invoicing for vendor bills) store the vendor {@code id} (plus a copy of the
 * name for display) and never define their own Vendor class.
 *
 * @param id           e.g. "V-001"
 * @param name         legal / display name
 * @param contactEmail where purchase orders are sent
 */
public record Vendor(String id, String name, String contactEmail) {
}
