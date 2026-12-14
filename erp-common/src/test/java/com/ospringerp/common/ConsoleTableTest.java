package com.ospringerp.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ConsoleTableTest {

    @Test
    void rendersAlignedAsciiTable() {
        String out = new ConsoleTable("ID", "Qty").addRow("P-1", 5).addRow("P-22", 120).render();
        String expected = """
                +------+-----+
                | ID   | Qty |
                +------+-----+
                | P-1  |   5 |
                | P-22 | 120 |
                +------+-----+
                """;
        assertEquals(expected, out);
    }

    @Test
    void showsPlaceholderWhenEmpty() {
        assertTrue(new ConsoleTable("ID", "Name").render().contains("(no records)"));
    }

    @Test
    void rejectsWrongCellCount() {
        assertThrows(IllegalArgumentException.class, () -> new ConsoleTable("A", "B").addRow("only one"));
    }
}
