package com.ospringerp.accounting.core.export;

import java.util.Locale;

/** File formats a report can be exported to. CSV opens directly in Microsoft Excel. */
public enum ExportFormat {

    CSV("csv"),
    PDF("pdf");

    private final String extension;

    ExportFormat(String extension) {
        this.extension = extension;
    }

    public String extension() {
        return extension;
    }

    /** {@code "csv"}, {@code "excel"}, {@code "xls"} or {@code "pdf"}, any case. */
    public static ExportFormat parse(String text) {
        String value = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        return switch (value) {
            case "csv", "excel", "xls", "xlsx" -> CSV;
            case "pdf" -> PDF;
            default -> throw new IllegalArgumentException("Unknown format: " + text + " (use csv or pdf)");
        };
    }
}
