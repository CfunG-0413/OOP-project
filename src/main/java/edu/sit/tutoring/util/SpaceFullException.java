package edu.sit.tutoring.util;

/** No study space is free or big enough for the booking. */
public final class SpaceFullException extends RuntimeException {

    public SpaceFullException(String message) {
        super(message);
    }
}
