package edu.sit.tutoring.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.sit.tutoring.data.DataManager;
import edu.sit.tutoring.data.DataPaths;
import edu.sit.tutoring.model.AvailabilitySlot;
import edu.sit.tutoring.model.PeerMentor;
import edu.sit.tutoring.model.Reservation;
import edu.sit.tutoring.model.Student;
import edu.sit.tutoring.model.StudySpace;
import edu.sit.tutoring.model.TutoringRequest;
import edu.sit.tutoring.model.enums.RequestStatus;
import edu.sit.tutoring.model.enums.SpaceType;
import edu.sit.tutoring.util.SpaceFullException;
import org.junit.jupiter.api.function.Executable;
import java.util.Arrays;
import java.nio.file.DirectoryStream;

/**
 * Assignment (D16): the suggestion is the first free space in search order, and one request
 * can hold only one active booking.
 */
class AssignmentServiceTest {

    private static final Path ROOT = Path.of("target", "test-data", "AssignmentServiceTest");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 1);
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);
    private static final LocalTime TEN = LocalTime.of(10, 0);
    private static final LocalTime ELEVEN = LocalTime.of(11, 0);

    private DataManager manager;
    private AssignmentService assignment;
    private Student amina;
    private StudySpace small;
    private StudySpace large;

    @BeforeEach
    void freshStore() throws IOException {
        deleteQuietly(ROOT);
        manager = new DataManager(new DataPaths(ROOT));
        manager.loadAll();

        amina = new Student("U-0001", "Amina Yusuf", "amina", "amina@student.sit.edu",
                "salt", "hash", true, TODAY, "BSc Computing", 2, Arrays.asList(), Arrays.asList());
        manager.getData().addUser(amina);
        manager.getData().addUser(new PeerMentor("U-0002", "Bilal Khan", "bilal",
                "bilal@student.sit.edu", "salt", "hash", true, TODAY, Arrays.asList("CS102"), Arrays.asList()));

        small = space("SP-001", "Huddle 2", 4);
        large = space("SP-002", "Hall", 30);
        manager.getData().addSpace(small);
        manager.getData().addSpace(large);

        manager.getData().addRequest(new TutoringRequest("RQ-0001", "U-0001", "U-0002",
                "CS102", "", RequestStatus.ACCEPTED, TODAY, TODAY));
        manager.getData().addRequest(new TutoringRequest("RQ-0002", "U-0001", "U-0002",
                "CS102", "", RequestStatus.PENDING, TODAY, null));
        manager.saveAll();

        assignment = new AssignmentService(manager);
    }

    @AfterEach
    void cleanUp() throws IOException {
        deleteQuietly(ROOT);
    }

    @Test
    void theSuggestionIsTheSmallestFreeSpace() {
        assertEquals("SP-001", assignment.suggestSpace("RQ-0001", MONDAY, TEN, ELEVEN).getId());
    }

    @Test
    void withNothingFreeTheSuggestionSaysSoInsteadOfReturningNull() {
        new ReservationService(manager).createReservation(amina, "RQ-0001", "SP-001",
                MONDAY, TEN, ELEVEN);

        SpaceFullException refused = assertThrows(SpaceFullException.class, new Executable() {
            @Override
            public void execute() {
                assignment.suggestSpace("RQ-0001", MONDAY.plusDays(1), TEN, ELEVEN);
            }
        });

        assertTrue(refused.getMessage().contains("No space"), refused.getMessage());
    }

    @Test
    void assigningCreatesExactlyOneActiveReservation() {
        Reservation booking = assignment.assign(amina, "RQ-0001", "SP-001", MONDAY, TEN, ELEVEN);

        assertTrue(booking.isActive());
        assertEquals("RQ-0001", booking.getRequestId());
        assertEquals(1, manager.getData().getReservations().size());
    }

    @Test
    void assigningTwiceIsRefusedWithTheExistingReservation() {
        assignment.assign(amina, "RQ-0001", "SP-001", MONDAY, TEN, ELEVEN);

        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                assignment.assign(amina, "RQ-0001", "SP-002", MONDAY, TEN, ELEVEN);
            }
        });

        assertTrue(refused.getMessage().contains("already has a space"), refused.getMessage());
        assertEquals(1, manager.getData().getReservations().size());
    }

    @Test
    void aPendingRequestCannotBeAssigned() {
        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                assignment.assign(amina, "RQ-0002", "SP-001", MONDAY, TEN, ELEVEN);
            }
        });

        assertTrue(refused.getMessage().contains("accepted"), refused.getMessage());
    }

    @Test
    void anUnknownRequestIsRefused() {
        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                assignment.suggestSpace("RQ-9999", MONDAY, TEN, ELEVEN);
            }
        });
    }

    // ------------------------------------------------------------------ helpers

    private static StudySpace space(String id, String name, int capacity) {
        return new StudySpace(id, name, "Block A", capacity, SpaceType.HUDDLE_SPACE, true,
                Arrays.asList(new AvailabilitySlot("SL-" + id.substring(3), AvailabilitySlot.OWNER_SPACE,
                        id, DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0))));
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
