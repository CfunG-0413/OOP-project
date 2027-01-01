package edu.sit.tutoring.model;

/** Small checks shared by the model classes. */
final class ModelChecks {

    private ModelChecks() {
    }

    static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }

    static int requirePositive(int value, String field) {
        if (value <= 0) {
            throw new IllegalArgumentException(field + " must be greater than zero, was " + value);
        }
        return value;
    }
}
