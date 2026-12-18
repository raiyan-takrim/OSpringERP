package com.ospringerp.procurement.api;

/**
 * On-time delivery performance of one vendor, calculated from its fully received purchase orders
 * (RECEIVED or BILLED). A PO is on time if it was fully received on or before its expected date.
 *
 * @param vendorId          e.g. "V-001"
 * @param vendorName        vendor name
 * @param receivedOrders    fully received purchase orders
 * @param onTimeOrders      of those, received on or before the expected date
 * @param averageDaysLate   average delay over all received orders (on-time orders count as 0)
 * @param overdueOpenOrders CONFIRMED / PARTIALLY_RECEIVED orders already past their expected date
 * @param grade             "A - Excellent" (&ge; 90% on time), "B - Good" (&ge; 75%), "C - Fair" (&ge; 50%),
 *                          "D - Poor", or "Not rated" (no received orders yet)
 */
public record VendorRating(String vendorId, String vendorName, int receivedOrders, int onTimeOrders,
                           double averageDaysLate, int overdueOpenOrders, String grade) {

    /** Percentage of received orders that were on time (0 if none). */
    public int onTimePercent() {
        return receivedOrders == 0 ? 0 : Math.round(onTimeOrders * 100f / receivedOrders);
    }
}
