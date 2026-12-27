package edu.sit.tutoring.util;

import java.nio.file.Path;

/** The error type for failed CSV reads and writes. */
public class DataAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public static DataAccessException saveFailed(Path file, Throwable cause) {
        return new DataAccessException(
                "Could not save data (" + file.getFileName()
                        + "). Your change is in memory only — check the data folder, then save again.",
                cause);
    }

    public static DataAccessException loadFailed(Path file, Throwable cause) {
        return new DataAccessException(
                "Could not read " + file.getFileName()
                        + ". The file is open in another program, or not readable.",
                cause);
    }
}
