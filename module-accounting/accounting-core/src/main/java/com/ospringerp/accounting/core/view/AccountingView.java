package com.ospringerp.accounting.core.view;

import com.ospringerp.common.ConsoleTable;
import com.ospringerp.accounting.api.Account;
import java.util.List;

/** All Accounting console output, shared by the Spring menu and the Gogo commands. */
public final class AccountingView {

    private AccountingView() {
    }

    public static String list(List<Account> items) {
        ConsoleTable table = new ConsoleTable("Code", "Name", "Type", "Balance");
        for (Account e : items) {
            table.addRow(e.id(), e.name(), e.type(), e.balance());
        }
        return "Accounts [PLACEHOLDER - owner replaces]\n" + table.render();
    }
}
