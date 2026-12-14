package com.ospringerp.accounting.api;

import com.ospringerp.common.Money;

/** PLACEHOLDER - owner replaces: minimal Account record - extend it with the fields your use cases need. */
public record Account(String id /* account code */, String name, String type, Money balance) {
}
