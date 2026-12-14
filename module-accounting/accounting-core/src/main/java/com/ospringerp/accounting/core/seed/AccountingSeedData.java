package com.ospringerp.accounting.core.seed;

import com.ospringerp.common.Money;
import com.ospringerp.accounting.api.Account;
import com.ospringerp.accounting.core.repository.AccountRepository;
import java.util.List;

/** PLACEHOLDER - owner replaces: demo data (fictional). */
public final class AccountingSeedData {

    private AccountingSeedData() {
    }

    public static List<Account> data() {
        return List.of(
                new Account("1000", "Cash at Bank", "Asset", Money.of("85000.00")),
                new Account("1100", "Accounts Receivable", "Asset", Money.of("5840.00")),
                new Account("2000", "Accounts Payable", "Liability", Money.of("4800.00")),
                new Account("4000", "Sales Revenue", "Income", Money.of("12210.00")),
                new Account("5000", "Purchases", "Expense", Money.of("6150.00")));
    }

    public static void load(AccountRepository repository) {
        data().forEach(repository::save);
    }
}
