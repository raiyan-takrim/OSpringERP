package com.ospringerp.inventory.api;

/**
 * A unit of measurement.
 *
 * @param id          internal id, e.g. "MEA-001"
 * @param name        measurement name
 */
public record UnitOfMeasurement(String id, String name) {

}
