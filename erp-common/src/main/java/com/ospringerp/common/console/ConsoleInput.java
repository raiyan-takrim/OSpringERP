package com.ospringerp.common.console;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * Line-based console input shared by all module menus.
 * Every read method returns {@code null} when input has ended (Ctrl+Z / Ctrl+D or end of a piped file),
 * so menus can exit cleanly.
 */
public final class ConsoleInput {

    private final BufferedReader reader;
    private final PrintStream out;

    public ConsoleInput(InputStream in, PrintStream out) {
        this.reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        this.out = out;
    }

    /** Prints the prompt and reads one trimmed line; {@code null} at end of input. */
    public String readLine(String prompt) {
        out.print(prompt);
        out.flush();
        try {
            String line = reader.readLine();
            return line == null ? null : line.trim();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Reads a non-empty line, asking again if blank; {@code null} at end of input. */
    public String readRequired(String prompt) {
        while (true) {
            String line = readLine(prompt);
            if (line == null || !line.isEmpty()) {
                return line;
            }
            out.println("A value is required.");
        }
    }

    /** Reads a whole number, asking again until valid; {@code null} at end of input. */
    public Integer readInt(String prompt) {
        while (true) {
            String line = readLine(prompt);
            if (line == null) {
                return null;
            }
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                out.println("Please enter a whole number.");
            }
        }
    }
}
