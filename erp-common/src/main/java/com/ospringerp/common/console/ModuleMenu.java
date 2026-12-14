package com.ospringerp.common.console;

import java.io.PrintStream;

/**
 * One module's interactive console menu. Framework-free on purpose:
 * the Spring runtime collects every {@code ModuleMenu} bean into the main menu automatically,
 * so adding a module never requires editing a shared file.
 */
public interface ModuleMenu {

    /** Position in the main menu (1 = Sales, 2 = Procurement, 3 = Inventory, 4 = Invoicing, 5 = Accounting). */
    int order();

    /** Title shown in the main menu, e.g. "Inventory &amp; Warehouse Management". */
    String title();

    /**
     * Runs the module's sub-menu until the user chooses "back" (0) or input ends.
     *
     * @param in  shared console input (never create your own reader on System.in)
     * @param out where to print
     */
    void open(ConsoleInput in, PrintStream out);
}
