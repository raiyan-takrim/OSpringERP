package com.ospringerp.accounting.osgi;

import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.accounting.core.view.AccountingView;

/** Gogo command {@code accounting:list} (PLACEHOLDER - owner replaces). */
public class AccountingCommands {

    private final AccountingService service;

    public AccountingCommands(AccountingService service) {
        this.service = service;
    }

    /** {@code accounting:list} */
    public void list() {
        System.out.print(AccountingView.list(service.listAccounts()));
    }
}
