package edu.sit.tutoring.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.nio.file.DirectoryStream;

/**
 * DataPaths says where the store lives; this test pins the file names and the "create on
 * first run" behaviour without touching the real {@code data/} folder.
 */
class DataPathsTest {

    private static final Path ROOT = Path.of("target", "test-data", "DataPathsTest");

    private DataPaths paths;

    @BeforeEach
    void freshFolder() throws IOException {
        deleteQuietly(ROOT);
        paths = new DataPaths(ROOT);
    }

    @AfterEach
    void cleanUp() throws IOException {
        deleteQuietly(ROOT);
    }

    @Test
    void createsTheFolderOnlyWhenAsked() {
        assertTrue(Files.notExists(ROOT));

        paths.ensureDataDir();

        assertTrue(Files.isDirectory(ROOT));
    }

    @Test
    void resolvingTwiceDoesNotFail() {
        paths.ensureDataDir();
        paths.ensureDataDir();

        assertTrue(Files.isDirectory(ROOT));
    }

    @Test
    void putsEveryFileUnderTheRoot() {
        for (Path file : paths.allFiles()) {
            assertEquals(ROOT, file.getParent(), file.toString());
            assertTrue(file.getFileName().toString().endsWith(".csv"), file.toString());
        }
    }

    @Test
    void ownsSixDistinctFiles() {
        List<Path> files = paths.allFiles();

        assertEquals(6, files.size());
        int distinct = 0;
        for (int i = 0; i < files.size(); i++) {
            if (files.indexOf(files.get(i)) == i) {
                distinct++;
            }
        }
        assertEquals(6, distinct);
        assertEquals(ROOT.resolve("availability.csv"), paths.availabilityFile());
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
