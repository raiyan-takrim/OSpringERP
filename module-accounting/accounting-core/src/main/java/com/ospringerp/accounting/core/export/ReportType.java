package com.ospringerp.accounting.core.export;

import java.util.Locale;

/** The financial reports that can be exported. */
public enum ReportType {

    TRIAL_BALANCE("trial-balance"),
    PROFIT_AND_LOSS("profit-and-loss"),
    BALANCE_SHEET("balance-sheet");

    private final String fileName;

    ReportType(String fileName) {
        this.fileName = fileName;
    }

    /** Base of the exported file name, e.g. {@code profit-and-loss}. */
    public String fileName() {
        return fileName;
    }

    /** {@code tb}, {@code pl} or {@code bs} (the Gogo command names), or the full name, any case. */
    public static ReportType parse(String text) {
        String value = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        return switch (value) {
            case "tb", "trialbalance", "trial-balance" -> TRIAL_BALANCE;
            case "pl", "p&l", "profit-and-loss" -> PROFIT_AND_LOSS;
            case "bs", "balancesheet", "balance-sheet" -> BALANCE_SHEET;
            default -> throw new IllegalArgumentException("Unknown report: " + text + " (use tb, pl or bs)");
        };
    }
}
