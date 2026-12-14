package com.ospringerp.accounting.spring;

import com.ospringerp.common.console.ConsoleInput;
import com.ospringerp.common.console.ModuleMenu;
import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.accounting.core.view.AccountingView;
import java.io.PrintStream;
import org.springframework.stereotype.Component;

/** Accounting sub-menu (PLACEHOLDER - owner replaces), collected automatically by the main menu. */
@Component
public class AccountingMenu implements ModuleMenu {

    private final AccountingService service;

    public AccountingMenu(AccountingService service) {
        this.service = service;
    }

    @Override
    public int order() {
        return 5;
    }

    @Override
    public String title() {
        return "Accounting & Financial Reporting";
    }

    @Override
    public void open(ConsoleInput in, PrintStream out) {
        while (true) {
            out.println();
            out.println("--- " + title() + " ---");
            out.println("1. List accounts");
            out.println("0. Back");
            Integer choice = in.readInt("Choose: ");
            if (choice == null || choice == 0) {
                return;
            }
            if (choice == 1) {
                out.print(AccountingView.list(service.listAccounts()));
            } else {
                out.println("Unknown option.");
            }
        }
    }
}
