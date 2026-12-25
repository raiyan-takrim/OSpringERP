package com.ospringerp.accounting.core.export;

import java.util.List;

/**
 * A financial report as a plain table, independent of the file format. CSV and PDF writers render the same
 * document. Cells are {@code String} or {@code Money}; writers format {@code Money} for their medium.
 *
 * @param notes lines printed under the table, e.g. "Debits equal credits."
 */
public record ReportDocument(String title, String subtitle, List<String> headers, List<Row> rows,
                             List<String> notes) {

    public ReportDocument {
        headers = List.copyOf(headers);
        rows = List.copyOf(rows);
        notes = List.copyOf(notes);
    }

    /**
     * One table row.
     *
     * @param emphasis section headings and totals, printed in bold in the PDF
     */
    public record Row(List<Object> cells, boolean emphasis) {

        public Row {
            cells = List.copyOf(cells);
        }

        public static Row of(Object... cells) {
            return new Row(List.of(cells), false);
        }

        public static Row bold(Object... cells) {
            return new Row(List.of(cells), true);
        }
    }
}
