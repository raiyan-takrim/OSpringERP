package com.ospringerp.common;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Renders a plain-ASCII table (safe for the Windows console). Example:
 * <pre>
 * String s = new ConsoleTable("ID", "Name").addRow("P-001", "Oak Plank").render();
 * </pre>
 * Numbers are right-aligned, everything else left-aligned.
 */
public final class ConsoleTable {

    private final String[] headers;
    private final List<String[]> rows = new ArrayList<>();
    private final boolean[] numeric;

    public ConsoleTable(String... headers) {
        if (headers.length == 0) {
            throw new IllegalArgumentException("at least one column is required");
        }
        this.headers = headers.clone();
        this.numeric = new boolean[headers.length];
        Arrays.fill(numeric, true);
    }

    public ConsoleTable addRow(Object... cells) {
        if (cells.length != headers.length) {
            throw new IllegalArgumentException(
                    "expected " + headers.length + " cells but got " + cells.length);
        }
        String[] row = new String[cells.length];
        for (int i = 0; i < cells.length; i++) {
            row[i] = cells[i] == null ? "" : String.valueOf(cells[i]);
            if (!(cells[i] instanceof Number)) {
                numeric[i] = false;
            }
        }
        rows.add(row);
        return this;
    }

    public int rowCount() {
        return rows.size();
    }

    public String render() {
        int[] width = new int[headers.length];
        for (int i = 0; i < headers.length; i++) {
            width[i] = headers[i].length();
        }
        for (String[] row : rows) {
            for (int i = 0; i < row.length; i++) {
                width[i] = Math.max(width[i], row[i].length());
            }
        }
        boolean[] rightAlign = rows.isEmpty() ? new boolean[headers.length] : numeric;

        StringBuilder sb = new StringBuilder();
        String border = border(width);
        sb.append(border);
        sb.append(line(headers, width, new boolean[headers.length]));
        sb.append(border);
        if (rows.isEmpty()) {
            int inner = border.length() - 3; // minus "|" + "|" + newline
            sb.append('|').append(pad(" (no records)", inner, false)).append("|\n");
        }
        for (String[] row : rows) {
            sb.append(line(row, width, rightAlign));
        }
        sb.append(border);
        return sb.toString();
    }

    @Override
    public String toString() {
        return render();
    }

    private static String border(int[] width) {
        StringBuilder sb = new StringBuilder("+");
        for (int w : width) {
            sb.append("-".repeat(w + 2)).append('+');
        }
        return sb.append('\n').toString();
    }

    private static String line(String[] cells, int[] width, boolean[] right) {
        StringBuilder sb = new StringBuilder("|");
        for (int i = 0; i < cells.length; i++) {
            sb.append(' ').append(pad(cells[i], width[i], right[i])).append(" |");
        }
        return sb.append('\n').toString();
    }

    private static String pad(String s, int width, boolean right) {
        String spaces = " ".repeat(Math.max(0, width - s.length()));
        return right ? spaces + s : s + spaces;
    }
}
