package io.github.baakiai.baaki.invoice;

public enum EventType {
    CREATED,
    CORRECTED,
    PART_PAID,
    PAID,
    /** A payment was undone, so more is owed again. */
    REOPENED,
    REMINDER_SENT,
    CLIENT_PROMISED,
    CLIENT_REPORTED_PROBLEM,
    CLIENT_SAYS_PAID,
    CLIENT_REPLIED
}
