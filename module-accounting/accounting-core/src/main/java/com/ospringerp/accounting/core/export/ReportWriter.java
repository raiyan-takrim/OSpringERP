package com.ospringerp.accounting.core.export;

import java.io.IOException;
import java.io.OutputStream;

/** Renders a {@link ReportDocument} in one file format. */
public interface ReportWriter {

    /** Writes the whole document; does not close {@code out}. */
    void write(ReportDocument document, OutputStream out) throws IOException;
}
