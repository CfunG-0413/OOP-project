package edu.sit.tutoring.util;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

public final class InputValidator {

    public static final int MIN_PASSWORD_LENGTH = 8;

    private static final int MAX_USERNAME_LENGTH = 30;
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");

    public static final String CREDENTIALS_REQUIRED = "Enter your username and password.";
    public static final String NAME_REQUIRED = "Enter your full name.";
    public static final String USERNAME_REQUIRED = "Choose a username.";
    public static final String USERNAME_HAS_SPACES = "A username cannot contain spaces.";
    public static final String USERNAME_TOO_LONG =
            "Keep your username to " + MAX_USERNAME_LENGTH + " characters or fewer.";
    public static final String EMAIL_REQUIRED = "Enter your email address.";
    public static final String EMAIL_INVALID =
            "Enter a valid email address, e.g. name@student.sit.edu.";
    public static final String PROGRAM_REQUIRED = "Enter your programme.";
    public static final String YEAR_INVALID = "Enter your year of study as a number, e.g. 2.";
    public static final String PASSWORD_REQUIRED = "Enter your password.";
    public static final String PASSWORD_TOO_SHORT =
            "Use at least " + MIN_PASSWORD_LENGTH + " characters for your password.";
    public static final String PASSWORD_MISMATCH = "The two passwords do not match.";
    public static final String TIME_INVALID = "Enter a time as HH:mm, e.g. 09:00.";
    public static final String DATE_REQUIRED = "Choose a first and last date for the range.";
    public static final String SEATS_INVALID =
            "Enter the number of seats as a whole number, e.g. 4.";

    private InputValidator() {
    }

    /** Returns an error message, or null when the value is fine. */
    public static String textProblem(String value, String message) {
        return value == null || value.isBlank() ? message : null;
    }

    public static String usernameProblem(String value) {
        String missing = textProblem(value, USERNAME_REQUIRED);
        // return the message if the input is empty
        if (missing != null) {
            return missing;
        }
        // return the message if the username has a space inside
        String trimmed = value.trim();
        if (hasWhitespace(trimmed)) {
            return USERNAME_HAS_SPACES;
        }
        // return the message if the length of the username is > the required
        return trimmed.length() > MAX_USERNAME_LENGTH ? USERNAME_TOO_LONG : null;
    }

    // check white spaces
    public static boolean hasWhitespace(String value) {
        if (value == null) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (Character.isWhitespace(value.charAt(i))) {
                return true;
            }
        }
        return false;
    }
// EMAILS
    public static String emailProblem(String value) {
        // check if the input is empty or not
        String missing = textProblem(value, EMAIL_REQUIRED);
        if (missing != null) {
            return missing;
        }
        // check if the input email matches the pattern
        return EMAIL.matcher(value.trim()).matches() ? null : EMAIL_INVALID;
    }

 //YEAR

    public static String yearProblem(String text) {
        // check if the input is empty or not
        if (text == null || text.isBlank()) {
            return YEAR_INVALID;
        }
        // check if the year in > 0
        try {
            return Integer.parseInt(text.trim()) > 0 ? null : YEAR_INVALID;
        } catch (NumberFormatException notANumber) {
            return YEAR_INVALID;
        }
    }
//PASSWORD
    public static String passwordProblem(char[] password) {
        //check if the input is empty and the length is equal with 0
        if (password == null || password.length == 0) {
            return PASSWORD_REQUIRED;
        }
        return password.length < MIN_PASSWORD_LENGTH ? PASSWORD_TOO_SHORT : null;
    }

    // TIME
    public static String timeProblem(String text) {
        // check if the input is empty
        if (text == null || text.isBlank()) {
            return TIME_INVALID;
        }
        try {
            LocalTime.parse(text.trim());
            return null;
        } catch (DateTimeParseException notATime) {
            return TIME_INVALID;
        }
    }

    public static String dateProblem(LocalDate date) {
        return date == null ? DATE_REQUIRED : null;
    }

    public static LocalTime requireTime(String text) {
        // check the time is validated
        String problem = timeProblem(text);
        if (problem != null) {
            throw new IllegalArgumentException(problem);
        }
        return LocalTime.parse(text.trim());
    }

    public static LocalDate requireDate(LocalDate date) {
        String problem = dateProblem(date);
        if (problem != null) {
            throw new IllegalArgumentException(problem);
        }
        return date;
    }

    public static int requireNumber(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(SEATS_INVALID);
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException notANumber) {
            throw new IllegalArgumentException(SEATS_INVALID);
        }
    }

    public static String confirmationProblem(char[] password, char[] confirmation) {
        char[] expected = password == null ? new char[0] : password;
        char[] given = confirmation == null ? new char[0] : confirmation;
        return Arrays.equals(expected, given) ? null : PASSWORD_MISMATCH;
    }

    /** Same checks as above, but throws the message instead of returning it. */
    public static String requireText(String value, String message) {
        String problem = textProblem(value, message);
        if (problem != null) {
            throw new IllegalArgumentException(problem);
        }
        return value.trim();
    }

    public static String requireUsername(String value) {
        String problem = usernameProblem(value);
        if (problem != null) {
            throw new IllegalArgumentException(problem);
        }
        return value.trim();
    }

    public static String requireEmail(String value) {
        String problem = emailProblem(value);
        if (problem != null) {
            throw new IllegalArgumentException(problem);
        }
        return value.trim();
    }

    public static void requirePassword(char[] password) {
        String problem = passwordProblem(password);
        if (problem != null) {
            throw new IllegalArgumentException(problem);
        }
    }

    public static int requireYear(int yearOfStudy) {
        if (yearOfStudy <= 0) {
            throw new IllegalArgumentException(YEAR_INVALID);
        }
        return yearOfStudy;
    }

    public static int yearOfStudy(String text) {
        try {
            return requireYear(Integer.parseInt(text.trim()));
        } catch (NumberFormatException | NullPointerException notANumber) {
            throw new IllegalArgumentException(YEAR_INVALID);
        }
    }

    public static Form form() {
        return new Form();
    }

    /** Collects all form problems so the user sees them at once. */
    public static final class Form {

        private final List<String> messages = new ArrayList<>();

        private Form() {
        }

        public Form text(String value, String message) {
            add(textProblem(value, message));
            return this;
        }

        public Form username(String value) {
            add(usernameProblem(value));
            return this;
        }

        public Form email(String value) {
            add(emailProblem(value));
            return this;
        }

        public Form year(String text) {
            add(yearProblem(text));
            return this;
        }

        public Form password(char[] password, char[] confirmation) {
            String problem = passwordProblem(password);
            add(problem);
            if (problem == null) {
                add(confirmationProblem(password, confirmation));
            }
            return this;
        }

        public boolean isValid() {
            return messages.isEmpty();
        }

        public List<String> messages() {
            return Collections.unmodifiableList(messages);
        }

        public String summary() {
            return String.join("\n", messages);
        }

        private void add(String problem) {
            if (problem != null) {
                messages.add(problem);
            }
        }
    }
}
