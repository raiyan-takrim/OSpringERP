package com.ospringerp.invoicing.api;

/** Payment terms: due date = invoice date + days. */
public enum PaymentTerm {
    IMMEDIATE(0, "Due immediately"),
    NET_7(7, "Net 7"),
    NET_14(14, "Net 14"),
    NET_30(30, "Net 30"),
    NET_60(60, "Net 60");

    private final int days;
    private final String label;

    PaymentTerm(int days, String label) {
        this.days = days;
        this.label = label;
    }

    public int days() {
        return days;
    }

    public String label() {
        return label;
    }
}
