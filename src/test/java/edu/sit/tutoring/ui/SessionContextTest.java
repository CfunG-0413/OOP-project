package edu.sit.tutoring.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import edu.sit.tutoring.model.Administrator;
import edu.sit.tutoring.model.Student;
import edu.sit.tutoring.model.User;
import edu.sit.tutoring.model.enums.UserRole;
import org.junit.jupiter.api.function.Executable;
import java.util.Arrays;

/**
 * The guard behind every protected screen (FR-04, D7): nobody signed in means nobody gets in,
 * a student never holds an administrator role, and signing out leaves nothing behind.
 */
class SessionContextTest {

    private static final LocalDate JOINED = LocalDate.of(2026, 11, 30);

    @Test
    void aFreshSessionIsSignedOutAndRefusesToHandOutAUser() {
        SessionContext session = new SessionContext();

        assertFalse(session.isSignedIn());
        assertNull(session.currentUser());
        assertThrows(IllegalStateException.class, new Executable() {
            @Override
            public void execute() {
                session.requireUser();
            }
        });
    }

    @Test
    void startingASessionExposesThatExactAccount() {
        SessionContext session = new SessionContext();
        User student = student();

        session.start(student);

        assertTrue(session.isSignedIn());
        assertSame(student, session.requireUser());
        assertEquals(student, session.currentUser());
        assertEquals(UserRole.STUDENT, session.requireUser().getRole());
    }

    @Test
    void aStudentMayNotOpenAnAdministratorScreen() {
        SessionContext session = signedInAs(student());

        assertFalse(session.hasRole(UserRole.ADMINISTRATOR));

        IllegalStateException refused = assertThrows(IllegalStateException.class, new Executable() {
            @Override
            public void execute() {
                session.requireRole(UserRole.ADMINISTRATOR);
            }
        });
        assertTrue(refused.getMessage().contains("ADMINISTRATOR"),
                "the refusal names the screen family that was asked for");
    }

    @Test
    void anAccountMayOpenItsOwnScreensOnly() {
        SessionContext session = signedInAs(student());

        session.requireRole(UserRole.STUDENT);
        assertEquals(UserRole.STUDENT, session.requireUser().getRole());

        SessionContext admin = signedInAs(administrator());
        admin.requireRole(UserRole.ADMINISTRATOR);
        assertThrows(IllegalStateException.class, new Executable() {
            @Override
            public void execute() {
                admin.requireRole(UserRole.STUDENT);
            }
        });
    }

    @Test
    void aSignedOutSessionHoldsNoRoleAtAll() {
        SessionContext session = new SessionContext();

        assertFalse(session.hasRole(UserRole.STUDENT));
        assertThrows(IllegalStateException.class, new Executable() {
            @Override
            public void execute() {
                session.requireRole(UserRole.STUDENT);
            }
        });
    }

    @Test
    void signingOutClearsTheSessionAndTheOldAccountCannotBeReachedAgain() {
        SessionContext session = signedInAs(student());

        session.signOut();

        assertFalse(session.isSignedIn());
        assertNull(session.currentUser());
        assertThrows(IllegalStateException.class, new Executable() {
            @Override
            public void execute() {
                session.requireUser();
            }
        });
        assertThrows(IllegalStateException.class, new Executable() {
            @Override
            public void execute() {
                session.requireRole(UserRole.STUDENT);
            }
        });
    }

    @Test
    void startingASessionWithoutAnAccountIsRefused() {
        SessionContext session = new SessionContext();

        assertThrows(NullPointerException.class, new Executable() {
            @Override
            public void execute() {
                session.start(null);
            }
        });
        assertFalse(session.isSignedIn());
    }

    private static SessionContext signedInAs(User user) {
        SessionContext session = new SessionContext();
        session.start(user);
        return session;
    }

    private static User student() {
        return new Student("U-0001", "Amina Yusuf", "amina", "amina@student.sit.edu",
                "salt", "hash", true, JOINED, "BSc Computing", 2, Arrays.asList(), Arrays.asList());
    }

    private static User administrator() {
        return new Administrator("U-0002", "Chen Wei", "chen", "chen@sit.edu.sg",
                "salt", "hash", true, JOINED, "Registrar");
    }
}
