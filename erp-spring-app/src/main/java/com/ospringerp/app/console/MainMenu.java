package com.ospringerp.app.console;

import com.ospringerp.common.console.ConsoleInput;
import com.ospringerp.common.console.ModuleMenu;
import java.io.PrintStream;
import java.util.Comparator;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Main console menu. Spring injects EVERY {@link ModuleMenu} bean found on the classpath,
 * so a module appears here just by adding its -spring jar - nobody edits this file.
 * Disabled in tests with {@code ospringerp.console.enabled=false}.
 */
@Component
@ConditionalOnProperty(prefix = "ospringerp.console", name = "enabled", havingValue = "true")
public class MainMenu implements CommandLineRunner {

    private final List<ModuleMenu> menus;

    public MainMenu(List<ModuleMenu> menus) {
        this.menus = menus.stream().sorted(Comparator.comparingInt(ModuleMenu::order)).toList();
    }

    @Override
    public void run(String... args) {
        PrintStream out = System.out;
        ConsoleInput in = new ConsoleInput(System.in, out);
        while (true) {
            out.println();
            out.println("========== OSpringERP (Spring Boot runtime) ==========");
            for (int i = 0; i < menus.size(); i++) {
                out.println((i + 1) + ". " + menus.get(i).title());
            }
            out.println("0. Exit");
            Integer choice = in.readInt("Choose: ");
            if (choice == null || choice == 0) {
                out.println("Goodbye.");
                return;
            }
            if (choice < 1 || choice > menus.size()) {
                out.println("Unknown option.");
                continue;
            }
            menus.get(choice - 1).open(in, out);
        }
    }
}
