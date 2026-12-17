package edu.sit.tutoring.model.enums;

/**
 * Lifecycle of a tutoring request: it starts {@code PENDING}, then the recipient accepts
 * or rejects it, or the sender cancels it. Nothing returns to {@code PENDING}, so the
 * status is a small one-way state machine.
 */
public enum RequestStatus {
    PENDING,
    ACCEPTED,
    REJECTED,
    CANCELLED
}
