package com.ospringerp.accounting.core.seed;

import com.ospringerp.common.Money;
import com.ospringerp.accounting.api.Account;
import com.ospringerp.accounting.api.AccountType;
import com.ospringerp.accounting.core.repository.AccountRepository;
import java.util.List;

/** PLACEHOLDER - owner replaces: demo data (fictional). */
public final class AccountingSeedData {

    private AccountingSeedData() {
    }

    public static List<Account> data() {
        return List.of(
                new Account("1000", "Cash at Bank", AccountType.ASSET, Money.of("85000.00"), true),
                new Account("1100", "Accounts Receivable", AccountType.ASSET, Money.of("5840.00"), true),
                new Account("2000", "Accounts Payable", AccountType.LIABILITY, Money.of("4800.00"), true),
                new Account("4000", "Sales Revenue", AccountType.INCOME, Money.of("12210.00"), true),
                new Account("5000", "Purchases", AccountType.EXPENSE, Money.of("6150.00"), true));
    }

    public static void load(AccountRepository repository) {
        data().forEach(repository::save);
    }
}
