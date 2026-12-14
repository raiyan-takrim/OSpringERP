package com.ospringerp.common;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Thread-safe sequential id generator, e.g. {@code new IdGenerator("SO", 3).next()} gives {@code SO-004}.
 */
public final class IdGenerator {

    private final String prefix;
    private final AtomicInteger counter;

    /**
     * @param prefix    id prefix, e.g. "SO", "PO", "INV"
     * @param lastUsed  last number already used by seed data (next id is lastUsed + 1)
     */
    public IdGenerator(String prefix, int lastUsed) {
        this.prefix = prefix;
        this.counter = new AtomicInteger(lastUsed);
    }

    public String next() {
        return String.format("%s-%03d", prefix, counter.incrementAndGet());
    }
}
