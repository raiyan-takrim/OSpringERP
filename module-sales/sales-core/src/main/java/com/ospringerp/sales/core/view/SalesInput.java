package com.ospringerp.sales.core.view;

import com.ospringerp.common.Money;
import com.ospringerp.sales.api.OrderLine;
import java.math.BigDecimal;

/**
 * Parses text typed by the user for both the Spring menu and OSGi Gogo commands, so both runtimes accept the
 * same formats and report the same error messages.
 */
public final class SalesInput {

    private SalesInput() {
    }

    /** Parses {@code "1250.50"}, {@code "1,250.50"} or {@code "RM 1250.50"}. */
    public static Money money(String text) {
        String cleaned = text == null ? "" : text.trim().replaceFirst("(?i)^RM\\s*", "").replace(",", "");
        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException("Not an amount: " + text + " (example: 1850.00)");
        }
        try {
            BigDecimal raw = new BigDecimal(cleaned);
            if (raw.scale() > 2) {
                throw new IllegalArgumentException("Amount allows at most 2 decimal places: " + text);
            }
            return new Money(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Not an amount: " + text + " (example: 1850.00)");
        }
    }

    /** Parses a positive monetary amount (> RM 0.00). */
    public static Money positiveMoney(String text) {
        Money amount = money(text);
        if (amount.compareTo(Money.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than RM 0.00: " + text);
        }
        return amount;
    }

    /** Parses a percentage such as {@code "15"}, {@code "12.5"} or {@code "15%"}. Blank returns 0. */
    public static BigDecimal percent(String text) {
        if (text == null || text.isBlank()) {
            return BigDecimal.ZERO;
        }
        String cleaned = text.trim().replace("%", "");
        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Not a percentage: " + text + " (example: 10 or 12.5)");
        }
    }

    /** Parses a whole number >= 0. */
    public static int nonNegativeInt(String text, String fieldName) {
        try {
            int value = Integer.parseInt(text == null ? "" : text.trim());
            if (value < 0) {
                throw new IllegalArgumentException(fieldName + " cannot be negative (was " + value + ")");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a whole number: " + text);
        }
    }

    /**
     * Parses a quotation line formatted as {@code productId:qty:unitPrice}, e.g. {@code P-004:6:420.00}.
     */
    public static OrderLine orderLine(String text) {
        String[] parts = text == null ? new String[0] : text.trim().split("\\s*:\\s*");
        if (parts.length != 3) {
            throw new IllegalArgumentException(
                    "Invalid line '" + text + "' (use productId:qty:unitPrice, e.g. P-004:6:420.00)");
        }
        String productId = parts[0].trim();
        int qty;
        try {
            qty = Integer.parseInt(parts[1].trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid quantity in '" + text + "'");
        }
        Money unitPrice = positiveMoney(parts[2]);
        return new OrderLine(productId, qty, unitPrice);
    }
}
