package io.github.baakiai.baaki.invoice;

/** Lateness isn't a status: it depends on today's date, so it is worked out when needed. */
public enum InvoiceStatus {
    UNPAID,
    PAID
}
