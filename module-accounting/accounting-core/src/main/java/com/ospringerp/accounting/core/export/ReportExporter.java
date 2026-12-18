package com.ospringerp.accounting.core.export;

import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.accounting.core.view.AccountingInput;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;

/**
 * UC-ACC-06 Export financial reports to PDF/Excel. Builds the statement with {@link AccountingService} and
 * writes it into {@code directory} (created if needed), e.g. {@code exports/profit-and-loss_2026-01-01_2026-12-16.pdf}.
 * An existing file with the same name is replaced.
 */
public class ReportExporter {

    private final AccountingService service;
    private final Path directory;
    private final Clock clock;

    public ReportExporter(AccountingService service, Path directory) {
        this(service, directory, Clock.systemDefaultZone());
    }

    public ReportExporter(AccountingService service, Path directory, Clock clock) {
        this.service = Objects.requireNonNull(service, "service");
        this.directory = Objects.requireNonNull(directory, "directory");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Path directory() {
        return directory;
    }

    /**
     * Exports from typed text, so the Spring menu and the Gogo command behave the same.
     * Blank {@code to} = today; blank {@code from} = 1 January of the {@code to} year (profit and loss only).
     *
     * @param report {@code tb}, {@code pl} or {@code bs}
     * @param format {@code csv} or {@code pdf}
     */
    public Path export(String report, String format, String from, String to) {
        ReportType type = ReportType.parse(report);
        ExportFormat fileFormat = ExportFormat.parse(format);
        LocalDate end = AccountingInput.date(to, LocalDate.now(clock));
        LocalDate start = AccountingInput.date(from, end.withDayOfYear(1));
        return export(type, fileFormat, start, end);
    }

    /**
     * Exports one report.
     *
     * @param from start date for the profit and loss (ignored by the other reports)
     * @param to   end date for the profit and loss, as-of date for the trial balance and balance sheet
     * @return the absolute path of the written file
     * @throws IllegalArgumentException if a date is missing or the range is invalid
     * @throws UncheckedIOException     if the file cannot be written
     */
    public Path export(ReportType type, ExportFormat format, LocalDate from, LocalDate to) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(format, "format");
        ReportDocument document;
        String dates;
        switch (type) {
            case TRIAL_BALANCE -> {
                document = FinancialReports.trialBalance(service.trialBalance(to));
                dates = String.valueOf(to);
            }
            case PROFIT_AND_LOSS -> {
                document = FinancialReports.profitAndLoss(service.profitAndLoss(from, to));
                dates = from + "_" + to;
            }
            case BALANCE_SHEET -> {
                document = FinancialReports.balanceSheet(service.balanceSheet(to));
                dates = String.valueOf(to);
            }
            default -> throw new IllegalArgumentException("Unknown report: " + type);
        }
        Path file = directory.resolve(type.fileName() + "_" + dates + "." + format.extension()).toAbsolutePath();
        ReportWriter writer = format == ExportFormat.CSV ? new CsvReportWriter()
                : new PdfReportWriter(LocalDate.now(clock));
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream out = Files.newOutputStream(file)) {
                writer.write(document, out);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write " + file + ": " + e.getMessage(), e);
        }
        return file;
    }
}
