package com.ospringerp.accounting.core.seed;

import static com.ospringerp.accounting.api.JournalLine.credit;
import static com.ospringerp.accounting.api.JournalLine.debit;

import com.ospringerp.accounting.api.Account;
import com.ospringerp.accounting.api.AccountType;
import com.ospringerp.accounting.api.JournalEntry;
import com.ospringerp.accounting.api.TaxCode;
import com.ospringerp.accounting.core.repository.AccountRepository;
import com.ospringerp.accounting.core.repository.JournalEntryRepository;
import com.ospringerp.accounting.core.repository.TaxCodeRepository;
import com.ospringerp.common.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Demo data (fictional) for a small furniture SME, financial year 2026.
 * <p>
 * Balances are never stored: they are computed from the journal entries below, so the books always balance.
 * The codes in {@code StandardAccounts} (1000, 1100, 2000, 4000, 5000) must stay: Invoicing posts to them.
 */
public final class AccountingSeedData {

    /** Number of seeded journal entries (JE-001 .. JE-006): the next posted entry is JE-007. */
    public static final int JOURNAL_ENTRY_COUNT = 6;

    private AccountingSeedData() {
    }

    public static List<Account> accounts() {
        return List.of(
                Account.of("1000", "Cash at Bank", AccountType.ASSET),
                Account.of("1100", "Accounts Receivable", AccountType.ASSET),
                Account.of("2000", "Accounts Payable", AccountType.LIABILITY),
                Account.of("2100", "SST Payable", AccountType.LIABILITY),
                Account.of("3000", "Owner's Capital", AccountType.EQUITY),
                Account.of("3100", "Retained Earnings", AccountType.EQUITY),
                Account.of("4000", "Sales Revenue", AccountType.INCOME),
                Account.of("5000", "Purchases", AccountType.EXPENSE),
                Account.of("6000", "Rent Expense", AccountType.EXPENSE));
    }

    public static List<JournalEntry> journalEntries() {
        return List.of(
                entry("JE-001", "2026-01-01", "OPENING", "Opening balances: owner's capital paid in",
                        "1000", "3000", "80000.00"),
                entry("JE-002", "2026-11-05", "NOV-SALES", "Credit sales, November (summary)",
                        "1100", "4000", "12210.00"),
                entry("JE-003", "2026-11-12", "NOV-PURCHASES", "Purchases on credit, November (summary)",
                        "5000", "2000", "6150.00"),
                entry("JE-004", "2026-11-20", "NOV-RECEIPTS", "Customer receipts, November (summary)",
                        "1000", "1100", "6370.00"),
                entry("JE-005", "2026-11-25", "NOV-PAYMENTS", "Vendor payments, November (summary)",
                        "2000", "1000", "1350.00"),
                entry("JE-006", "2026-11-30", "NOV-RENT", "Shop rent, November",
                        "6000", "1000", "2500.00"));
    }

    /** Malaysian Sales and Service Tax (SST) rates. */
    public static List<TaxCode> taxCodes() {
        return List.of(
                new TaxCode("EXEMPT", "Exempt / not taxable", new BigDecimal("0.00")),
                new TaxCode("SST-5", "Sales tax 5%", new BigDecimal("5.00")),
                new TaxCode("SST-10", "Sales tax 10%", new BigDecimal("10.00")),
                new TaxCode("ST-6", "Service tax 6%", new BigDecimal("6.00")),
                new TaxCode("ST-8", "Service tax 8%", new BigDecimal("8.00")));
    }

    /** Loads the chart of accounts, the seeded journal entries and the tax codes. */
    public static void load(AccountRepository accounts, JournalEntryRepository journalEntries,
                            TaxCodeRepository taxCodes) {
        accounts().forEach(accounts::save);
        journalEntries().forEach(journalEntries::save);
        taxCodes().forEach(taxCodes::save);
    }

    private static JournalEntry entry(String id, String date, String source, String description,
                                      String debitCode, String creditCode, String amount) {
        Money money = Money.of(amount);
        return new JournalEntry(id, LocalDate.parse(date), source, description,
                List.of(debit(debitCode, money), credit(creditCode, money)));
    }
}
