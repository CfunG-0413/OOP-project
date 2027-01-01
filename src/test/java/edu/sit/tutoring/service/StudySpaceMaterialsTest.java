package edu.sit.tutoring.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.sit.tutoring.data.DataManager;
import edu.sit.tutoring.data.DataPaths;
import edu.sit.tutoring.model.StudySpace;
import edu.sit.tutoring.model.enums.SpaceType;

/** Study materials listed for a space (presentation feedback, after D20). */
class StudySpaceMaterialsTest {

    private static final Path ROOT = Path.of("target", "test-data", "StudySpaceMaterialsTest");

    private DataManager manager;
    private StudySpaceService spaces;

    @BeforeEach
    void freshStore() throws IOException {
        deleteTree(ROOT);
        manager = new DataManager(new DataPaths(ROOT));
        manager.loadAll();
        spaces = new StudySpaceService(manager);
    }

    @AfterEach
    void cleanUp() throws IOException {
        deleteTree(ROOT);
    }

    @Test
    void materialsAreSavedAndReloaded() {
        spaces.createSpace("Huddle 2", "Block A", 4, SpaceType.HUDDLE_SPACE,
                "  Whiteboard, projector, 4 power outlets  ");

        assertEquals("Whiteboard, projector, 4 power outlets",
                manager.getData().getSpaces().get(0).getMaterials());
        assertTrue(readSpacesFile().contains("materials"), "spaces.csv has a materials column");

        DataManager reopened = new DataManager(new DataPaths(ROOT));
        reopened.loadAll();
        assertEquals("Whiteboard, projector, 4 power outlets",
                reopened.getData().getSpaces().get(0).getMaterials());
    }

    @Test
    void materialsCanBeEditedAndTheChangeSurvivesARestart() {
        StudySpace space = spaces.createSpace("Lab 1", "Block B", 12,
                SpaceType.CLASSROOM, "Computers");
        spaces.updateSpace(space, "Lab 1", "Block B", 12, SpaceType.CLASSROOM,
                "Computers, projector, whiteboard");

        DataManager reopened = new DataManager(new DataPaths(ROOT));
        reopened.loadAll();
        assertEquals("Computers, projector, whiteboard",
                reopened.getData().getSpaces().get(0).getMaterials());
    }

    @Test
    void aSpacesFileWithoutAMaterialsColumnStillLoads() throws IOException {
        Files.createDirectories(ROOT);
        Files.writeString(ROOT.resolve("spaces.csv"),
                "id,name,location,capacity,type,active\n"
                        + "SP-001,Launge,Near Library,2,HUDDLE_SPACE,true\n");

        manager.loadAll();

        assertEquals(1, manager.getData().getSpaces().size());
        assertEquals("", manager.getData().getSpaces().get(0).getMaterials());
    }

    private String readSpacesFile() {
        try {
            return Files.readString(ROOT.resolve("spaces.csv"));
        } catch (IOException cause) {
            throw new AssertionError(cause);
        }
    }

    private static void deleteTree(Path folder) throws IOException {
        if (Files.notExists(folder)) {
            return;
        }
        try (var paths = Files.walk(folder)) {
            paths.sorted((a, b) -> b.compareTo(a)).forEach(path -> {
                try {
                    Files.delete(path);
                } catch (IOException ignored) {
                    // Best effort in a test folder.
                }
            });
        }
    }
}
