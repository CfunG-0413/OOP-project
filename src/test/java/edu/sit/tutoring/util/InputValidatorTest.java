package edu.sit.tutoring.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import java.util.Arrays;

/**
 * The boundary table for every rule a form applies (D7): the value just outside a rule is
 * refused, the value just inside it is accepted, and the sentence is the same one the
 * services throw — so a screen and a service cannot disagree about the same text.
 */
class InputValidatorTest {

    @Test
    void blankTextIsRefusedAndAnyTextIsAccepted() {
        for (String blank : new String[] {null, "", "   ", "\t"}) {
            assertEquals(InputValidator.NAME_REQUIRED,
                    InputValidator.textProblem(blank, InputValidator.NAME_REQUIRED));
        }
        assertNull(InputValidator.textProblem("Amina Yusuf", InputValidator.NAME_REQUIRED));
    }

    @Test
    void emailBoundaries() {
        for (String valid : new String[] {"amina@student.sit.edu", "a.b+tag@sit.edu.sg", "x@y.io"}) {
            assertNull(InputValidator.emailProblem(valid), valid + " should be accepted");
        }
        for (String blank : new String[] {null, "", "   "}) {
            assertEquals(InputValidator.EMAIL_REQUIRED, InputValidator.emailProblem(blank));
        }
        for (String malformed : new String[] {"amina", "amina@", "@sit.edu", "amina @sit.edu"}) {
            assertEquals(InputValidator.EMAIL_INVALID, InputValidator.emailProblem(malformed),
                    malformed + " should be refused for its shape");
        }
    }

    @Test
    void usernameBoundaries() {
        assertNull(InputValidator.usernameProblem("s1234567"));
        assertNull(InputValidator.usernameProblem("a".repeat(30)), "30 characters is still fine");
        assertEquals(InputValidator.USERNAME_REQUIRED, InputValidator.usernameProblem("  "));
        assertEquals(InputValidator.USERNAME_HAS_SPACES, InputValidator.usernameProblem("ami na"));
        assertEquals(InputValidator.USERNAME_TOO_LONG,
                InputValidator.usernameProblem("a".repeat(31)));
    }

    @Test
    void yearBoundaries() {
        assertNull(InputValidator.yearProblem("1"));
        assertNull(InputValidator.yearProblem(" 8 "));
        for (String invalid : new String[] {null, "", " ", "0", "-2", "2.5", "two"}) {
            assertEquals(InputValidator.YEAR_INVALID, InputValidator.yearProblem(invalid));
        }
    }

    @Test
    void passwordBoundaries() {
        assertEquals(InputValidator.PASSWORD_REQUIRED, InputValidator.passwordProblem(new char[0]));
        assertEquals(InputValidator.PASSWORD_REQUIRED, InputValidator.passwordProblem(null));
        assertEquals(InputValidator.PASSWORD_TOO_SHORT,
                InputValidator.passwordProblem("1234567".toCharArray()));
        assertNull(InputValidator.passwordProblem("12345678".toCharArray()),
                "eight characters is the boundary itself and is accepted");

        assertNull(InputValidator.confirmationProblem(
                "12345678".toCharArray(), "12345678".toCharArray()));
        assertEquals(InputValidator.PASSWORD_MISMATCH, InputValidator.confirmationProblem(
                "12345678".toCharArray(), "12345679".toCharArray()));
    }

    @Test
    void anEmptyFormReportsEveryMissingFieldAtOnce() {
        InputValidator.Form form = InputValidator.form()
                .text("", InputValidator.NAME_REQUIRED)
                .email("")
                .username("")
                .password(new char[0], new char[0])
                .text("", InputValidator.PROGRAM_REQUIRED)
                .year("");

        assertFalse(form.isValid());
        assertEquals(Arrays.asList(InputValidator.NAME_REQUIRED, InputValidator.EMAIL_REQUIRED,
                        InputValidator.USERNAME_REQUIRED, InputValidator.PASSWORD_REQUIRED,
                        InputValidator.PROGRAM_REQUIRED, InputValidator.YEAR_INVALID),
                form.messages(), "one sentence per field, in the order the fields were checked");
        assertEquals(6, form.summary().lines().count(), "each sentence gets its own line");
    }

    @Test
    void aMismatchIsOnlyReportedWhenThereIsAPasswordToCompare() {
        InputValidator.Form mismatch = InputValidator.form().password(
                "Sit#2026!pass".toCharArray(), "Sit#2026!pas".toCharArray());
        assertEquals(Arrays.asList(InputValidator.PASSWORD_MISMATCH), mismatch.messages());

        InputValidator.Form empty = InputValidator.form()
                .password(new char[0], "Sit#2026!pass".toCharArray());
        assertEquals(Arrays.asList(InputValidator.PASSWORD_REQUIRED), empty.messages(),
                "an empty password is one problem, not two");
    }

    @Test
    void aCompleteFormIsValid() {
        InputValidator.Form form = InputValidator.form()
                .text("Amina Yusuf", InputValidator.NAME_REQUIRED)
                .email("amina@student.sit.edu")
                .username("s1234567")
                .password("Sit#2026!pass".toCharArray(), "Sit#2026!pass".toCharArray())
                .text("BSc Computing", InputValidator.PROGRAM_REQUIRED)
                .year("2");

        assertTrue(form.isValid());
        assertTrue(form.messages().isEmpty());
        assertEquals("", form.summary());
    }

    @Test
    void theThrowingHelpersUseTheSameSentencesAsTheForm() {
        assertEquals("Amina", InputValidator.requireText("  Amina  ", InputValidator.NAME_REQUIRED));
        assertEquals("s1234567", InputValidator.requireUsername(" s1234567 "));
        assertEquals("amina@student.sit.edu",
                InputValidator.requireEmail(" amina@student.sit.edu "));
        assertEquals(2, InputValidator.yearOfStudy(" 2 "));

        assertEquals(InputValidator.NAME_REQUIRED, assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                InputValidator.requireText(" ", InputValidator.NAME_REQUIRED);
            }
        }).getMessage());
        assertEquals(InputValidator.EMAIL_INVALID, assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                InputValidator.requireEmail("amina");
            }
        }).getMessage());
        assertEquals(InputValidator.PASSWORD_TOO_SHORT, assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                InputValidator.requirePassword("short".toCharArray());
            }
        }).getMessage());
        assertEquals(InputValidator.YEAR_INVALID, assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                InputValidator.requireYear(0);
            }
        }).getMessage());
        assertEquals(InputValidator.YEAR_INVALID, assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                InputValidator.yearOfStudy("two");
            }
        }).getMessage());
    }
}
