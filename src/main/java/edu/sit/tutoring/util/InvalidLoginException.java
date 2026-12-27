package edu.sit.tutoring.util;

/** A failed sign-in or a wrong current password. */
public class InvalidLoginException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public static final String NEUTRAL_MESSAGE = "Incorrect username or password.";

    public InvalidLoginException() {
        super(NEUTRAL_MESSAGE);
    }

    public InvalidLoginException(String message) {
        super(message);
    }
}
