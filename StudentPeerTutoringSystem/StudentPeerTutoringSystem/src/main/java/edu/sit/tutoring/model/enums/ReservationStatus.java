package edu.sit.tutoring.model.enums;

/**
 * A reservation is either live or cancelled. Cancelling keeps the row so the booking
 * history stays readable (blueprint 4.4 rule 3); it does not delete anything.
 */
public enum ReservationStatus {
    ACTIVE,
    CANCELLED
}
