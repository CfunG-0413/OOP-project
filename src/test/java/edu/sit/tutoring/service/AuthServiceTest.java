package edu.sit.tutoring.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.sit.tutoring.data.DataManager;
import edu.sit.tutoring.data.DataPaths;
import edu.sit.tutoring.model.PeerMentor;
import edu.sit.tutoring.model.User;
import edu.sit.tutoring.model.enums.UserRole;
import edu.sit.tutoring.util.InvalidLoginException;
import org.junit.jupiter.api.function.Executable;
import java.nio.file.DirectoryStream;

/**
 * The account rules (FR-01–FR-03): a registration reaches the CSV, a wrong password and an
 * unknown user are indistinguishable from the outside, a duplicate username is refused
 * case-insensitively even after a restart, and a changed password stops the old one working.
 *
 * <p>The store is a scratch folder under {@code target/test-data/} (AGENTS.md), so the
 * "written to CSV" assertions are about a real file and never about the project's own
 * {@code data/} folder.
 */
class AuthServiceTest {

    private static final Path ROOT = Path.of("target", "test-data", "AuthServiceTest");
    private static final String PASSWORD = "Sit#2026!pass";

    private DataManager manager;
    private AuthService auth;

    @BeforeEach
    void freshStore() throws IOException {
        deleteQuietly(ROOT);
        manager = new DataManager(new DataPaths(ROOT));
        manager.loadAll();
        auth = new AuthService(manager);
    }

    @AfterEach
    void cleanUp() throws IOException {
        deleteQuietly(ROOT);
    }

    // ------------------------------------------------------------------ registration

    @Test
    void registeredStudentIsWrittenToCsvAndCanSignIn() throws IOException {
        User created = registerAmina();

        assertEquals("U-0001", created.getId());
        String usersCsv = Files.readString(new DataPaths(ROOT).usersFile());
        assertTrue(usersCsv.contains("amina"), "the username row should be on disk");
        assertTrue(usersCsv.contains(created.getPasswordHash()), "the hash should be on disk");
        assertFalse(usersCsv.contains(PASSWORD), "the plaintext must never be written");

        User signedIn = auth.login("AMINA", PASSWORD.toCharArray());
        assertEquals(created, signedIn, "login returns the stored account, not a copy");
        assertEquals(UserRole.STUDENT, signedIn.getRole());
    }

    @Test
    void repeatedRegistrationContinuesTheIdsOfTheFile() {
        registerAmina();

        DataManager reopened = new DataManager(new DataPaths(ROOT));
        reopened.loadAll();
        AuthService afterRestart = new AuthService(reopened);

        User second = afterRestart.register("Bilal Khan", "bilal", "bilal@student.sit.edu",
                PASSWORD.toCharArray(), UserRole.STUDENT, "BSc Computing", 1);

        assertEquals("U-0002", second.getId());
    }

    @Test
    void duplicateUsernameIsRefusedCaseInsensitivelyEvenAfterARestart() {
        registerAmina();

        IllegalArgumentException onSameSession = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                auth.register("Someone Else", "Amina", "else@student.sit.edu",
                        PASSWORD.toCharArray(), UserRole.STUDENT, "BSc IT", 1);
            }
        });
        assertTrue(onSameSession.getMessage().contains("already taken"));

        DataManager reopened = new DataManager(new DataPaths(ROOT));
        reopened.loadAll();
        AuthService afterRestart = new AuthService(reopened);

        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                afterRestart.register("Someone Else", "AMINA", "else@student.sit.edu",
                        PASSWORD.toCharArray(), UserRole.STUDENT, "BSc IT", 1);
            }
        });
    }

    @Test
    void registrationRefusesBlankFieldsAndShortPasswords() {
        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                auth.register(" ", "u1",
                "u1@student.sit.edu", PASSWORD.toCharArray(), UserRole.STUDENT, "BSc IT", 1);
            }
        });
        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                auth.register("Name", " ",
                "u1@student.sit.edu", PASSWORD.toCharArray(), UserRole.STUDENT, "BSc IT", 1);
            }
        });
        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                auth.register("Name", "u1", "",
                PASSWORD.toCharArray(), UserRole.STUDENT, "BSc IT", 1);
            }
        });
        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                auth.register("Name", "u1",
                "u1@student.sit.edu", "short".toCharArray(), UserRole.STUDENT, "BSc IT", 1);
            }
        });
        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                auth.register("Name", "u1",
                "u1@student.sit.edu", PASSWORD.toCharArray(), UserRole.STUDENT, "", 1);
            }
        });
        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                auth.register("Name", "u1",
                "u1@student.sit.edu", PASSWORD.toCharArray(), UserRole.STUDENT, "BSc IT", 0);
            }
        });

        assertTrue(manager.getData().getUsers().isEmpty(), "nothing may be stored on a refusal");
    }

    @Test
    void mentorRegistrationNeedsNoProgrammeAndAdministratorCannotSelfRegister() {
        User mentor = auth.register("Bilal Khan", "bilal", "bilal@student.sit.edu",
                PASSWORD.toCharArray(), UserRole.PEER_MENTOR, "", 0);
        assertInstanceOf(PeerMentor.class, mentor);

        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                auth.register("Chen Wei", "admin",
                "chen@sit.edu.sg", PASSWORD.toCharArray(), UserRole.ADMINISTRATOR, "", 0);
            }
        });
    }

    // ------------------------------------------------------------------ login

    @Test
    void unknownUserAndWrongPasswordGiveTheSameMessage() {
        registerAmina();

        InvalidLoginException unknown = assertThrows(InvalidLoginException.class, new Executable() {
            @Override
            public void execute() {
                auth.login("nobody", PASSWORD.toCharArray());
            }
        });
        InvalidLoginException wrong = assertThrows(InvalidLoginException.class, new Executable() {
            @Override
            public void execute() {
                auth.login("amina", "Sit#2026!pasS".toCharArray());
            }
        });

        assertEquals(InvalidLoginException.NEUTRAL_MESSAGE, unknown.getMessage());
        assertEquals(unknown.getMessage(), wrong.getMessage(),
                "the banner must not say which half of the guess was wrong");
    }

    @Test
    void blankCredentialsAreRefusedWithTheSameNeutralMessage() {
        InvalidLoginException blank = assertThrows(InvalidLoginException.class, new Executable() {
            @Override
            public void execute() {
                auth.login("  ", PASSWORD.toCharArray());
            }
        });

        assertEquals(InvalidLoginException.NEUTRAL_MESSAGE, blank.getMessage());
    }

    // ------------------------------------------------------------------ change password

    @Test
    void changePasswordReplacesTheStoredHashAndTheOldPasswordStopsWorking() throws IOException {
        User user = registerAmina();
        String oldHash = user.getPasswordHash();

        auth.changePassword(user, PASSWORD.toCharArray(), "New#2026!pass".toCharArray());

        assertNotEquals(oldHash, user.getPasswordHash());
        assertThrows(InvalidLoginException.class, new Executable() {
            @Override
            public void execute() {
                auth.login("amina", PASSWORD.toCharArray());
            }
        });

        String usersCsv = Files.readString(new DataPaths(ROOT).usersFile());
        assertTrue(usersCsv.contains(user.getPasswordHash()), "the new hash must be saved");
        assertFalse(usersCsv.contains("New#2026!pass"));

        DataManager reopened = new DataManager(new DataPaths(ROOT));
        reopened.loadAll();
        AuthService afterRestart = new AuthService(reopened);
        assertEquals(user.getId(),
                afterRestart.login("amina", "New#2026!pass".toCharArray()).getId());
    }

    @Test
    void changePasswordRefusesAWrongCurrentPassword() {
        User user = registerAmina();
        String hash = user.getPasswordHash();

        InvalidLoginException refused = assertThrows(InvalidLoginException.class, new Executable() {
            @Override
            public void execute() {
                auth.changePassword(user, "not-my-password".toCharArray(),
                        "New#2026!pass".toCharArray());
            }
        });

        assertTrue(refused.getMessage().contains("current password"));
        assertEquals(hash, user.getPasswordHash(), "a refused change must not touch the store");
    }

    @Test
    void changePasswordRefusesAShortNewPassword() {
        User user = registerAmina();

        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                auth.changePassword(user, PASSWORD.toCharArray(), "short".toCharArray());
            }
        });
        assertEquals(user, auth.login("amina", PASSWORD.toCharArray()));
    }

    // ------------------------------------------------------------------ helpers

    private User registerAmina() {
        return auth.register("Amina Yusuf", "amina", "amina@student.sit.edu",
                PASSWORD.toCharArray(), UserRole.STUDENT, "BSc Computing", 2);
    }

    private static void deleteQuietly(Path folder) throws IOException {
        deleteTree(folder);
    }


    private static void deleteTree(Path folder) throws IOException {
        if (Files.notExists(folder)) {
            return;
        }
        if (Files.isDirectory(folder)) {
            DirectoryStream<Path> children = Files.newDirectoryStream(folder);
            try {
                for (Path child : children) {
                    deleteTree(child);
                }
            } finally {
                children.close();
            }
        }
        Files.deleteIfExists(folder);
    }
}
