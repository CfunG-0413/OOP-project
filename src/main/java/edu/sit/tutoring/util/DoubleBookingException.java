package edu.sit.tutoring.util;

/** A study space is already booked for part of the requested time. */
public final class DoubleBookingException extends RuntimeException {

    public DoubleBookingException(String message) {
        super(message);
    }
}
