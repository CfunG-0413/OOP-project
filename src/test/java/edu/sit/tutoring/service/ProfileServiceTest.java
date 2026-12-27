package edu.sit.tutoring.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.sit.tutoring.data.DataManager;
import edu.sit.tutoring.data.DataPaths;
import edu.sit.tutoring.model.PeerMentor;
import edu.sit.tutoring.model.Student;
import edu.sit.tutoring.model.Subject;
import edu.sit.tutoring.model.User;
import edu.sit.tutoring.model.enums.UserRole;
import org.junit.jupiter.api.function.Executable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.nio.file.DirectoryStream;

/**
 * A person edits only what is theirs (FR-05–FR-08): the contact block persists across a
 * restart, the identity fields cannot be touched at all, and a subject is only stored when
 * the catalogue knows it — in the catalogue's spelling.
 */
class ProfileServiceTest {

    private static final Path ROOT = Path.of("target", "test-data", "ProfileServiceTest");
    private static final LocalDate JOINED = LocalDate.of(2026, 11, 30);

    private DataManager manager;
    private ProfileService profiles;
    private Student student;
    private PeerMentor mentor;

    @BeforeEach
    void freshStore() throws IOException {
        deleteQuietly(ROOT);
        manager = new DataManager(new DataPaths(ROOT));
        manager.loadAll();

        manager.getData().addSubject(new Subject("MA201", "Discrete Mathematics"));
        manager.getData().addSubject(new Subject("CS102", "Databases"));
        manager.getData().addSubject(new Subject("IS310", "Systems Analysis"));

        student = new Student("U-0001", "Amina Yusuf", "amina", "amina@student.sit.edu",
                "salt", "hash", true, JOINED, "BSc Computing", 2, Arrays.asList(), Arrays.asList());
        manager.getData().addUser(student);

        mentor = new PeerMentor("U-0002", "Bilal Khan", "bilal", "bilal@student.sit.edu",
                "salt", "hash", true, JOINED, Arrays.asList(), Arrays.asList());
        manager.getData().addUser(mentor);

        manager.saveUsers();
        profiles = new ProfileService(manager);
    }

    @AfterEach
    void cleanUp() throws IOException {
        deleteQuietly(ROOT);
    }

    // ------------------------------------------------------------------ contact details

    @Test
    void anEditedContactBlockIsOnDiskAndSurvivesARestart() throws IOException {
        profiles.updateContact(student, "Amina Y. Yusuf", "amina.y@student.sit.edu");

        assertEquals("Amina Y. Yusuf", student.getFullName());
        assertEquals("amina.y@student.sit.edu", student.getEmail());
        assertTrue(Files.readString(new DataPaths(ROOT).usersFile())
                .contains("amina.y@student.sit.edu"), "the new address should be on disk");

        User reloaded = reopenedStore().getData().findByUsername("amina");
        assertEquals("Amina Y. Yusuf", reloaded.getFullName());
        assertEquals("amina.y@student.sit.edu", reloaded.getEmail());
    }

    @Test
    void aBlankNameOrAnInvalidEmailIsRefusedAndChangesNothing() {
        String[][] refusals = {
            {"   ", "amina@student.sit.edu"},
            {"Amina Yusuf", "not-an-address"},
            {"Amina Yusuf", "  "},
        };

        for (String[] attempt : refusals) {
            assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                profiles.updateContact(student, attempt[0], attempt[1]);
            }
        });
        }

        assertEquals("Amina Yusuf", student.getFullName());
        assertEquals("amina@student.sit.edu", student.getEmail());
    }

    @Test
    void anAccountCannotRenameItselfOrChangeRole() {
        profiles.updateContact(student, "Amina Yusuf", "amina@student.sit.edu");

        assertEquals("amina", student.getUsername());
        assertEquals("U-0001", student.getId());
        assertEquals(UserRole.STUDENT, student.getRole());
        assertEquals(JOINED, student.getCreatedAt());
    }

    // ------------------------------------------------------------------ subjects

    @Test
    void aMentorSubjectIsStoredInTheCatalogueSpellingAndSurvivesARestart() {
        profiles.addMentorSubject(mentor, "cs102");

        assertEquals(new HashSet<>(Arrays.asList("CS102")), mentor.getMentorSubjects());

        PeerMentor reloaded = (PeerMentor) reopenedStore().getData()
                .findByUsername("bilal");
        assertEquals(new HashSet<>(Arrays.asList("CS102")), reloaded.getMentorSubjects());
    }

    @Test
    void aSubjectOutsideTheCatalogueIsRefusedAndSoIsADuplicate() {
        IllegalArgumentException unknown = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                profiles.addMentorSubject(mentor, "CS999");
            }
        });
        assertTrue(unknown.getMessage().contains("catalogue"), unknown.getMessage());

        profiles.addMentorSubject(mentor, "CS102");
        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                profiles.addMentorSubject(mentor, "CS102");
            }
        });

        assertEquals(1, mentor.getMentorSubjects().size());
    }

    @Test
    void aStudentsTeachAndLearnListsAreSeparate() {
        profiles.addTeachSubject(student, "MA201");
        profiles.addLearnSubject(student, "CS102");

        assertEquals(new HashSet<>(Arrays.asList("MA201")), student.getTeachSubjects());
        assertEquals(new HashSet<>(Arrays.asList("CS102")), student.getLearnSubjects());

        profiles.removeTeachSubject(student, "MA201");

        assertTrue(student.getTeachSubjects().isEmpty());
        assertEquals(new HashSet<>(Arrays.asList("CS102")), student.getLearnSubjects(),
                "removing from one list must not touch the other");
    }

    @Test
    void removingASubjectThatIsNotListedIsRefused() {
        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                profiles.removeMentorSubject(mentor, "CS102");
            }
        });
        assertTrue(mentor.getMentorSubjects().isEmpty());
    }

    @Test
    void theCatalogueIsListedInCodeOrder() {
        List<String> codes = new ArrayList<>();
        for (Subject subject : profiles.listSubjects()) {
            codes.add(subject.getCode());
        }

        assertEquals(Arrays.asList("CS102", "IS310", "MA201"), codes);
    }

    // ------------------------------------------------------------------ helpers

    private DataManager reopenedStore() {
        DataManager reopened = new DataManager(new DataPaths(ROOT));
        reopened.loadAll();
        return reopened;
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
