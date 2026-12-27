package edu.sit.tutoring.data;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.sit.tutoring.model.Administrator;
import edu.sit.tutoring.model.AvailabilitySlot;
import edu.sit.tutoring.model.PeerMentor;
import edu.sit.tutoring.model.Reservation;
import edu.sit.tutoring.model.Student;
import edu.sit.tutoring.model.StudySpace;
import edu.sit.tutoring.model.Subject;
import edu.sit.tutoring.model.TutoringRequest;
import edu.sit.tutoring.model.User;
import edu.sit.tutoring.model.enums.RequestStatus;
import edu.sit.tutoring.model.enums.ReservationStatus;
import edu.sit.tutoring.model.enums.SpaceType;
import edu.sit.tutoring.util.PasswordUtil;
import java.util.Arrays;
import java.nio.file.DirectoryStream;

/**
 * Day 5's done-criterion: save everything, load it back, and get the same data.
 *
 * <p>The tests work in a scratch folder under {@code target/test-data/} (AGENTS.md), never
 * in the real {@code data/} folder, and delete it in {@code @AfterEach}. Each test starts
 * from an empty store, so the ids the fixture asks for are predictable: {@code U-0001…},
 * {@code SL-0001…}, {@code SP-001}, {@code RQ-0001}, {@code RS-0001}.
 */
class DataManagerRoundTripTest {

    private static final Path ROOT = Path.of("target", "test-data", "DataManagerRoundTripTest");
    private static final Path SNAPSHOT =
            Path.of("target", "test-data", "DataManagerRoundTripTest-snapshot");
    private static final String PASSWORD = "Sit#2026!pass";
    private static final LocalDate DAY = LocalDate.of(2026, 11, 27);

    private DataManager manager;

    private String salt;
    private String hash;
    private String studentId;
    private String mentorId;
    private String spaceId;
    private String requestId;

    @BeforeEach
    void freshStore() throws IOException {
        deleteQuietly(ROOT);
        deleteQuietly(SNAPSHOT);
        manager = new DataManager(new DataPaths(ROOT));
        manager.loadAll();
    }

    @AfterEach
    void cleanUp() throws IOException {
        deleteQuietly(ROOT);
        deleteQuietly(SNAPSHOT);
    }

    // ------------------------------------------------------------------ round trip

    @Test
    void roundTripPreservesEveryEntity() {
        populate(manager);
        manager.saveAll();

        DataManager reopened = new DataManager(new DataPaths(ROOT));
        assertEquals(0, reopened.loadAll(), "a file we just wrote must load without skips");

        AppData loaded = reopened.getData();
        assertEquals(3, loaded.getUsers().size());
        assertEquals(2, loaded.getSubjects().size());
        assertEquals(1, loaded.getSpaces().size());
        assertEquals(1, loaded.getRequests().size());
        assertEquals(1, loaded.getReservations().size());

        // Looked up in upper case on purpose: the username index is rebuilt after a load,
        // and rule 4.4.1 says usernames match case-insensitively.
        Student student = (Student) loaded.findByUsername("AMINA");
        assertEquals(studentId, student.getId());
        assertEquals("amina@sit.edu.sg", student.getEmail());
        assertEquals("BSc Computing", student.getProgram());
        assertEquals(2, student.getYearOfStudy());
        assertEquals(DAY, student.getCreatedAt());
        assertEquals(Arrays.asList("CS102"), List.copyOf(student.getTeachSubjects()));
        assertEquals(Arrays.asList("MATH101"), List.copyOf(student.getLearnSubjects()));
        assertEquals(salt, student.getPasswordSalt());
        assertEquals(hash, student.getPasswordHash());

        PeerMentor mentor = (PeerMentor) loaded.findByUsername("bilal");
        assertEquals(Arrays.asList("CS102"), List.copyOf(mentor.getMentorSubjects()));
        AvailabilitySlot mentorSlot = mentor.getAvailability().get(0);
        assertEquals(mentorId, mentorSlot.getOwnerId());
        assertEquals(AvailabilitySlot.OWNER_USER, mentorSlot.getOwnerType());
        assertEquals(DayOfWeek.TUESDAY, mentorSlot.getDay());
        assertEquals(LocalTime.of(9, 0), mentorSlot.getStart());
        assertEquals(LocalTime.of(11, 0), mentorSlot.getEnd());

        Administrator admin = (Administrator) loaded.findByUsername("admin");
        assertEquals("Course coordinator", admin.getStaffTitle());

        StudySpace space = loaded.getSpaces().get(0);
        assertEquals(spaceId, space.getId());
        // The comma in the location is what proves quoting survived the trip.
        assertEquals("Library, Level 3", space.getLocation());
        assertEquals(6, space.getCapacity());
        assertEquals(SpaceType.HUDDLE_SPACE, space.getType());
        assertEquals(1, space.getSlots().size());
        assertEquals(AvailabilitySlot.OWNER_SPACE, space.getSlots().get(0).getOwnerType());
        assertEquals(LocalTime.of(18, 0), space.getSlots().get(0).getEnd());

        TutoringRequest request = loaded.getRequests().get(0);
        assertEquals(requestId, request.getId());
        assertEquals(RequestStatus.ACCEPTED, request.getStatus());
        assertEquals("Normalisation, chapter 4. Please bring notes.", request.getMessage());
        assertEquals(DAY, request.getCreatedAt());
        assertEquals(DAY.plusDays(1), request.getRespondedAt());

        Reservation reservation = loaded.getReservations().get(0);
        assertEquals(LocalDate.of(2026, 12, 1), reservation.getDate());
        assertEquals(LocalTime.of(9, 0), reservation.getStart());
        assertEquals(LocalTime.of(10, 30), reservation.getEnd());
        assertEquals(ReservationStatus.ACTIVE, reservation.getStatus());
        assertEquals(studentId, reservation.getReservedById());
    }

    @Test
    void savingWhatWasJustLoadedProducesTheSameBytes() throws IOException {
        populate(manager);
        manager.saveAll();

        Files.createDirectories(SNAPSHOT);
        for (Path file : manager.getPaths().allFiles()) {
            Files.copy(file, SNAPSHOT.resolve(file.getFileName()));
        }

        manager.loadAll();
        manager.saveAll();

        for (Path file : manager.getPaths().allFiles()) {
            assertArrayEquals(
                    Files.readAllBytes(SNAPSHOT.resolve(file.getFileName())),
                    Files.readAllBytes(file),
                    "rewriting " + file.getFileName() + " changed its text");
        }
    }

    // ------------------------------------------------------------------ secrets

    @Test
    void plaintextPasswordNeverReachesAnyFile() throws IOException {
        populate(manager);
        manager.saveAll();

        for (Path file : manager.getPaths().allFiles()) {
            String text = Files.readString(file);
            assertFalse(text.contains(PASSWORD),
                    file.getFileName() + " contains the plaintext password");
        }

        String usersCsv = Files.readString(manager.getPaths().usersFile());
        for (User user : manager.getData().getUsers()) {
            assertTrue(usersCsv.contains(user.getPasswordHash()), "hash missing for " + user);
            assertTrue(usersCsv.contains(user.getPasswordSalt()), "salt missing for " + user);
            assertNotEquals(PASSWORD, user.getPasswordHash());
        }
        assertTrue(usersCsv.contains("salt,hash"), "the header must name the two columns");
    }

    // ------------------------------------------------------------------ write strategy

    @Test
    void previousVersionIsKeptAsBackupAndNoTempFileIsLeft() throws IOException {
        populate(manager);
        manager.saveAll();
        Path usersFile = manager.getPaths().usersFile();
        List<String> firstSave = Files.readAllLines(usersFile);

        PeerMentor mentor = (PeerMentor) manager.getData().findByUsername("bilal");
        mentor.setActive(false);
        manager.saveAll();

        Path backup = usersFile.resolveSibling("users.csv.bak");
        assertTrue(Files.exists(backup), "the previous file should have been copied to .bak");
        assertEquals(firstSave, Files.readAllLines(backup));
        assertNotEquals(firstSave, Files.readAllLines(usersFile));
        assertTrue(Files.notExists(usersFile.resolveSibling("users.csv.tmp")));
    }

    // ------------------------------------------------------------------ tolerant load

    @Test
    void missingFilesLoadAsAnEmptyStore() {
        assertEquals(0, manager.loadAll());
        assertTrue(manager.getData().getUsers().isEmpty());
        assertTrue(Files.isDirectory(ROOT), "loadAll creates the folder so it is visible");
    }

    @Test
    void corruptRowsAreSkippedAndCountedWhileTheRestLoads() throws IOException {
        populate(manager);
        manager.saveAll();

        Path usersFile = manager.getPaths().usersFile();
        List<String> lines = new ArrayList<>(Files.readAllLines(usersFile));
        // A known role replaced by a made-up one: correct width, unusable value.
        lines.add(lines.get(1).replace(",STUDENT,", ",WIZARD,"));
        // Three cells instead of fifteen.
        lines.add("U-9999,STUDENT,Too Few Columns");
        Files.write(usersFile, lines);

        DataManager reopened = new DataManager(new DataPaths(ROOT));

        assertEquals(2, reopened.loadAll());
        assertEquals(3, reopened.getData().getUsers().size());
        assertTrue(reopened.getData().findByUsername("amina") != null);
    }

    // ------------------------------------------------------------------ identity

    @Test
    void idsContinueAfterReloadInsteadOfColliding() {
        populate(manager);
        manager.saveAll();

        DataManager reopened = new DataManager(new DataPaths(ROOT));
        reopened.loadAll();

        assertEquals("U-0004", reopened.nextId(DataManager.ID_USER));
        assertEquals("SL-0003", reopened.nextId(DataManager.ID_SLOT));
        assertEquals("SP-002", reopened.nextId(DataManager.ID_SPACE));
        assertEquals("RQ-0002", reopened.nextId(DataManager.ID_REQUEST));
        assertEquals("RS-0002", reopened.nextId(DataManager.ID_RESERVATION));
    }

    // ------------------------------------------------------------------ fixture

    private void populate(DataManager target) {
        AppData data = target.getData();
        salt = PasswordUtil.newSaltBase64();
        hash = PasswordUtil.hash(PASSWORD.toCharArray(), salt);

        data.addSubject(new Subject("CS102", "Databases"));
        data.addSubject(new Subject("MATH101", "Discrete Mathematics"));

        studentId = target.nextId(DataManager.ID_USER);
        data.addUser(new Student(studentId, "Amina Yusuf", "amina", "amina@sit.edu.sg",
                salt, hash, true, DAY, "BSc Computing", 2,
                Arrays.asList("CS102"), Arrays.asList("MATH101")));

        mentorId = target.nextId(DataManager.ID_USER);
        PeerMentor mentor = new PeerMentor(mentorId, "Bilal Khan", "bilal", "bilal@sit.edu.sg",
                salt, hash, true, DAY.plusDays(1), Arrays.asList("CS102"), null);
        data.addUser(mentor);

        data.addUser(new Administrator(target.nextId(DataManager.ID_USER), "Chen Wei", "admin",
                "admin@sit.edu.sg", salt, hash, true, DAY.plusDays(2), "Course coordinator"));

        mentor.addAvailability(new AvailabilitySlot(target.nextId(DataManager.ID_SLOT),
                AvailabilitySlot.OWNER_USER, mentorId, DayOfWeek.TUESDAY,
                LocalTime.of(9, 0), LocalTime.of(11, 0)));

        spaceId = target.nextId(DataManager.ID_SPACE);
        StudySpace space = new StudySpace(spaceId, "Library Room 3", "Library, Level 3", 6,
                SpaceType.HUDDLE_SPACE, true, null);
        space.addSlot(new AvailabilitySlot(target.nextId(DataManager.ID_SLOT),
                AvailabilitySlot.OWNER_SPACE, spaceId, DayOfWeek.TUESDAY,
                LocalTime.of(8, 0), LocalTime.of(18, 0)));
        data.addSpace(space);

        requestId = target.nextId(DataManager.ID_REQUEST);
        data.addRequest(new TutoringRequest(requestId, studentId, mentorId, "CS102",
                "Normalisation, chapter 4.\nPlease bring notes.", RequestStatus.ACCEPTED,
                DAY, DAY.plusDays(1)));

        data.addReservation(new Reservation(target.nextId(DataManager.ID_RESERVATION),
                requestId, spaceId, studentId, LocalDate.of(2026, 12, 1),
                LocalTime.of(9, 0), LocalTime.of(10, 30), ReservationStatus.ACTIVE,
                DAY.plusDays(1)));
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
