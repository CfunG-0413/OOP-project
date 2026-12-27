package edu.sit.tutoring.data;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Gives the path of each CSV file under the data folder. */
public final class DataPaths {

    public static final Path DEFAULT_ROOT = Path.of("data");

    private final Path root;

    public DataPaths() {
        this(DEFAULT_ROOT);
    }

    public DataPaths(Path root) {
        this.root = Objects.requireNonNull(root, "root");
    }

    public Path dataDir() {
        return root;
    }

    public Path usersFile() {
        return root.resolve("users.csv");
    }

    public Path subjectsFile() {
        return root.resolve("subjects.csv");
    }

    public Path spacesFile() {
        return root.resolve("spaces.csv");
    }

    public Path availabilityFile() {
        return root.resolve("availability.csv");
    }

    public Path requestsFile() {
        return root.resolve("requests.csv");
    }

    public Path reservationsFile() {
        return root.resolve("reservations.csv");
    }

    public List<Path> allFiles() {
        List<Path> files = new ArrayList<>();
        files.add(usersFile());
        files.add(subjectsFile());
        files.add(spacesFile());
        files.add(availabilityFile());
        files.add(requestsFile());
        files.add(reservationsFile());
        return files;
    }

    public void ensureDataDir() {
        try {
            Files.createDirectories(root);
        } catch (IOException cause) {
            throw new UncheckedIOException("Cannot create data folder " + root, cause);
        }
    }
}
