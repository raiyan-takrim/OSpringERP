package com.ospringerp.accounting.core.export;

import com.ospringerp.accounting.core.export.ReportDocument.Row;
import com.ospringerp.common.Money;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * CSV for Microsoft Excel (RFC 4180): comma separated, CRLF line ends, fields with a comma, quote or line
 * break are quoted. Starts with a UTF-8 byte order mark so Excel detects the encoding. Amounts are plain
 * numbers ({@code 12210.00}) so Excel can sum them.
 */
public class CsvReportWriter implements ReportWriter {

    private static final String CRLF = "\r\n";
    private static final char BYTE_ORDER_MARK = '﻿';

    @Override
    public void write(ReportDocument document, OutputStream out) throws IOException {
        Writer writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
        writer.write(BYTE_ORDER_MARK);
        line(writer, List.of(document.title()));
        line(writer, List.of(document.subtitle()));
        writer.write(CRLF);
        line(writer, List.copyOf(document.headers()));
        for (Row row : document.rows()) {
            line(writer, row.cells());
        }
        for (String note : document.notes()) {
            line(writer, List.of(note));
        }
        writer.flush();
    }

    private static void line(Writer writer, List<?> cells) throws IOException {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                writer.write(',');
            }
            writer.write(field(cells.get(i)));
        }
        writer.write(CRLF);
    }

    /** Formats one cell; package-private for tests. */
    static String field(Object cell) {
        String text = cell instanceof Money money ? money.amount().toPlainString()
                : cell == null ? "" : cell.toString().strip();
        if (text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            return '"' + text.replace("\"", "\"\"") + '"';
        }
        return text;
    }
}
