package com.ospringerp.accounting.core.view;

import com.ospringerp.accounting.api.AccountType;
import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.common.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/**
 * Parses text typed by the user, for the Spring menu and the Gogo commands alike, so both runtimes accept the
 * same input and report the same errors. Every method throws {@link IllegalArgumentException} with a
 * message fit for {@link AccountingView#error(String)}.
 */
public final class AccountingInput {

    private AccountingInput() {
    }

    /** {@code "1250.50"}, {@code "1,250.50"} or {@code "RM 1250.50"}. */
    public static Money money(String text) {
        String cleaned = text == null ? "" : text.trim().replaceFirst("(?i)^RM\\s*", "").replace(",", "");
        try {
            return Money.of(cleaned);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Not an amount: " + text + " (example: 1250.50)");
        }
    }

    /** A positive amount, e.g. for a journal line. */
    public static Money positiveMoney(String text) {
        Money money = money(text);
        if (money.compareTo(Money.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be more than zero: " + text);
        }
        return money;
    }

    /** {@code "6"}, {@code "6.5"} or {@code "6%"}. */
    public static BigDecimal percent(String text) {
        String cleaned = text == null ? "" : text.trim().replace("%", "");
        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Not a percentage: " + text + " (example: 6 or 6.5)");
        }
    }

    /** Type name in any case, e.g. {@code "expense"}. */
    public static AccountType accountType(String text) {
        try {
            return AccountType.valueOf(text == null ? "" : text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown account type: " + text
                    + " (use ASSET, LIABILITY, EQUITY, INCOME or EXPENSE)");
        }
    }

    /**
     * One journal line: account code, D (debit) or C (credit), amount, separated by ':' or spaces,
     * e.g. {@code 6100:D:120.00} or {@code 1000 C 120}.
     */
    public static JournalLine journalLine(String text) {
        String[] parts = text == null ? new String[0] : text.trim().split("\\s*:\\s*|\\s+");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Not a journal line: " + text + " (use code:D|C:amount, e.g. 6000:D:150)");
        }
        Money amount = positiveMoney(parts[2]);
        return switch (parts[1].toUpperCase(Locale.ROOT)) {
            case "D", "DR" -> JournalLine.debit(parts[0], amount);
            case "C", "CR" -> JournalLine.credit(parts[0], amount);
            default -> throw new IllegalArgumentException("Side must be D (debit) or C (credit): " + text);
        };
    }

    /** {@code yyyy-mm-dd}; blank or {@code today} gives {@code defaultDate}. */
    public static LocalDate date(String text, LocalDate defaultDate) {
        if (text == null || text.isBlank() || text.trim().equalsIgnoreCase("today")) {
            return defaultDate;
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Not a date: " + text + " (use yyyy-mm-dd, e.g. 2026-12-31)");
        }
    }

    /** {@code yyyy-mm}, e.g. {@code 2026-11}. */
    public static YearMonth month(String text) {
        try {
            return YearMonth.parse(text == null ? "" : text.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Not a month: " + text + " (use yyyy-mm, e.g. 2026-11)");
        }
    }
}
