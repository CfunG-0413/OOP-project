package edu.sit.tutoring.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.nio.file.DirectoryStream;

/**
 * A hand-edited file must not stop the application (R4, NFR-06).
 *
 * <p>Each case writes a deliberately broken file and asserts two things: the bad line is
 * skipped and counted, and the good lines beside it still load. "The app started but lost
 * everything" would pass a weaker test and fail the requirement.
 */
class DataManagerCorruptionTest {

    private static final Path ROOT = Path.of("target", "test-data", "DataManagerCorruptionTest");
    private static final String USER_HEADER =
            "id,role,fullName,username,email,salt,hash,active,program,yearOfStudy,staffTitle,"
                    + "teachSubjects,learnSubjects,mentorSubjects,createdAt";

    private DataPaths paths;

    @BeforeEach
    void freshFolder() throws IOException {
        deleteQuietly(ROOT);
        paths = new DataPaths(ROOT);
        paths.ensureDataDir();
    }

    @AfterEach
    void cleanUp() throws IOException {
        deleteQuietly(ROOT);
    }

    @Test
    void aRowWithTheWrongNumberOfColumnsIsSkippedAndReported() throws IOException {
        write("users.csv", USER_HEADER, studentRow("U-0001", "amina"), "U-0002,STUDENT,Too Short");

        DataManager manager = load();

        assertEquals(1, manager.getData().getUsers().size());
        assertEquals(1, manager.loadAll(), "the short row is counted, not thrown");
    }

    @Test
    void aRowWithAnUnparsableDateIsSkipped() throws IOException {
        write("users.csv", USER_HEADER,
                studentRow("U-0001", "amina"),
                "U-0002,STUDENT,Zara Idris,zara,zara@student.sit.edu,salt,hash,true,"
                        + "BSc IT,1,,,,,not-a-date");

        DataManager manager = load();

        assertEquals(1, manager.getData().getUsers().size());
        assertNull(manager.getData().findByUsername("zara"));
    }

    @Test
    void aRowWithAnUnknownRoleIsSkipped() throws IOException {
        write("users.csv", USER_HEADER,
                studentRow("U-0001", "amina"),
                "U-0002,TEACHER,Some One,some,some@student.sit.edu,salt,hash,true,,,,,,2026-12-01");

        DataManager manager = load();

        assertEquals(1, manager.getData().getUsers().size());
        assertEquals(1, manager.loadAll());
    }

    @Test
    void aDuplicateUsernameKeepsTheFirstRowAndSkipsTheSecond() throws IOException {
        write("users.csv", USER_HEADER,
                studentRow("U-0001", "amina"),
                studentRow("U-0002", "amina"));

        DataManager manager = load();

        assertEquals(1, manager.getData().getUsers().size());
        assertEquals("U-0001", manager.getData().findByUsername("amina").getId());
        assertEquals(1, manager.loadAll());
    }

    @Test
    void aSlotPointingAtAMissingOwnerIsSkipped() throws IOException {
        write("users.csv", USER_HEADER, studentRow("U-0001", "amina"));
        write("availability.csv", "slotId,ownerType,ownerId,dayOfWeek,startTime,endTime",
                "SL-0001,USER,U-9999,MONDAY,09:00,10:00");

        DataManager manager = load();

        assertEquals(1, manager.getData().getUsers().size());
        assertEquals(1, manager.loadAll(), "an orphan slot is a file error worth reporting");
    }

    @Test
    void anEmptyFolderSeedsTheDemoDataButAnExistingRowBlocksIt() throws IOException {
        DataManager empty = new DataManager(paths);
        empty.loadAll();

        assertTrue(empty.seedIfEmpty(), "a first run gets the demo set");
        assertEquals(4, empty.getData().getUsers().size());

        DataManager again = new DataManager(paths);
        again.loadAll();
        assertFalse(again.seedIfEmpty(), "existing data is never replaced");
        assertEquals(4, again.getData().getUsers().size());
    }

    // ------------------------------------------------------------------ helpers

    private DataManager load() {
        DataManager manager = new DataManager(paths);
        manager.loadAll();
        return manager;
    }

    private static String studentRow(String id, String username) {
        return id + ",STUDENT,Amina Yusuf," + username + "," + username
                + "@student.sit.edu,salt,hash,true,BSc Computing,2,,,,,2026-12-01";
    }

    private void write(String file, String... lines) throws IOException {
        Files.write(paths.dataDir().resolve(file), String.join("\n", lines).getBytes(StandardCharsets.UTF_8));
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
