package com.ospringerp.accounting.api;

import com.ospringerp.common.Money;
import java.time.LocalDate;
import java.util.List;

/**
 * Trial balance: every account with a non-zero balance at {@code asOf}.
 * In correct books {@code totalDebit} equals {@code totalCredit}.
 */
public record TrialBalance(LocalDate asOf, List<TrialBalanceLine> lines, Money totalDebit, Money totalCredit) {

    public TrialBalance {
        lines = List.copyOf(lines);
    }
}
