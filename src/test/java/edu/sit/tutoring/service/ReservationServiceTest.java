package edu.sit.tutoring.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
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
import edu.sit.tutoring.model.enums.ReservationStatus;
import edu.sit.tutoring.model.enums.SpaceType;
import edu.sit.tutoring.util.DoubleBookingException;
import edu.sit.tutoring.util.SpaceFullException;
import org.junit.jupiter.api.function.Executable;
import java.util.ArrayList;
import java.util.Arrays;
import java.nio.file.DirectoryStream;

/**
 * Booking rules (D14): adjacent allowed, one minute of overlap refused, cancel frees the
 * window, and only an accepted request of your own can be booked.
 *
 * <p>The fixture is one space open Mondays 09:00–17:00 with four seats, and one accepted
 * request between Amina and Bilal, so every test differs from the baseline in exactly one
 * thing.
 */
class ReservationServiceTest {

    private static final Path ROOT = Path.of("target", "test-data", "ReservationServiceTest");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 1);
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);

    private DataManager manager;
    private ReservationService reservations;
    private Student amina;
    private PeerMentor bilal;
    private Student zara;
    private StudySpace huddle;
    private TutoringRequest accepted;

    @BeforeEach
    void freshStore() throws IOException {
        deleteQuietly(ROOT);
        manager = new DataManager(new DataPaths(ROOT));
        manager.loadAll();

        amina = new Student("U-0001", "Amina Yusuf", "amina", "amina@student.sit.edu",
                "salt", "hash", true, TODAY, "BSc Computing", 2, Arrays.asList(), Arrays.asList());
        bilal = new PeerMentor("U-0002", "Bilal Khan", "bilal", "bilal@student.sit.edu",
                "salt", "hash", true, TODAY, Arrays.asList("CS102"), Arrays.asList());
        zara = new Student("U-0003", "Zara Idris", "zara", "zara@student.sit.edu",
                "salt", "hash", true, TODAY, "BSc IT", 1, Arrays.asList(), Arrays.asList());
        manager.getData().addUser(amina);
        manager.getData().addUser(bilal);
        manager.getData().addUser(zara);

        huddle = new StudySpace("SP-001", "Huddle 2", "Block A", 4, SpaceType.HUDDLE_SPACE,
                true, Arrays.asList(new AvailabilitySlot("SL-0001", AvailabilitySlot.OWNER_SPACE,
                        "SP-001", DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0))));
        manager.getData().addSpace(huddle);

        accepted = new TutoringRequest("RQ-0001", "U-0001", "U-0002", "CS102", "",
                RequestStatus.ACCEPTED, TODAY, TODAY);
        manager.getData().addRequest(accepted);
        manager.saveAll();

        reservations = new ReservationService(manager, Clock.fixed(
                TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault()));
    }

    @AfterEach
    void cleanUp() throws IOException {
        deleteQuietly(ROOT);
    }

    @Test
    void aBookingIsStoredActiveAndSurvivesARestart() {
        Reservation booking = book("RQ-0001", "SP-001", MONDAY, "10:00", "11:00");

        assertEquals(ReservationStatus.ACTIVE, booking.getStatus());
        assertEquals("RS-0001", booking.getId());
        assertEquals("U-0001", booking.getReservedById());
        assertEquals(1, reopenedStore().getData().getReservations().size());
    }

    @Test
    void anAdjacentBookingIsAllowed() {
        book("RQ-0001", "SP-001", MONDAY, "10:00", "11:00");

        Reservation second = book("RQ-0001", "SP-001", MONDAY, "11:00", "12:00");

        assertEquals(ReservationStatus.ACTIVE, second.getStatus());
        assertEquals(2, manager.getData().getReservations().size());
    }

    @Test
    void oneMinuteOfOverlapIsRefusedWithTheConflictingTime() {
        book("RQ-0001", "SP-001", MONDAY, "10:00", "11:00");

        DoubleBookingException refused = assertThrows(DoubleBookingException.class, new Executable() {
            @Override
            public void execute() {
                book("RQ-0001", "SP-001", MONDAY, "10:59", "11:30");
            }
        });

        assertTrue(refused.getMessage().contains("10:00"), refused.getMessage());
        assertTrue(refused.getMessage().contains("11:00"), refused.getMessage());
        assertEquals(1, manager.getData().getReservations().size());
    }

    @Test
    void cancellingFreesTheWindowAgain() {
        Reservation booking = book("RQ-0001", "SP-001", MONDAY, "10:00", "11:00");

        reservations.cancel(booking.getId(), amina);
        assertFalse(booking.isActive());

        Reservation again = book("RQ-0001", "SP-001", MONDAY, "10:00", "11:00");
        assertEquals(ReservationStatus.ACTIVE, again.getStatus());
        assertEquals(2, manager.getData().getReservations().size(),
                "the cancelled row stays as history");
    }

    @Test
    void aRequestTheCallerIsNotPartOfIsRefused() {
        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                reservations.createReservation(zara, "RQ-0001", "SP-001", MONDAY,
                        LocalTime.of(10, 0), LocalTime.of(11, 0));
            }
        });

        assertTrue(refused.getMessage().contains("your own"), refused.getMessage());
    }

    @Test
    void aPendingRequestIsRefused() {
        accepted.respond(RequestStatus.REJECTED, TODAY);

        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                book("RQ-0001", "SP-001", MONDAY, "10:00", "11:00");
            }
        });

        assertTrue(refused.getMessage().contains("accepted"), refused.getMessage());
    }

    @Test
    void aSpaceThatIsNotOpenThenIsRefused() {
        LocalDate tuesday = MONDAY.plusDays(1);

        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                book("RQ-0001", "SP-001", tuesday, "10:00", "11:00");
            }
        });

        assertTrue(refused.getMessage().contains("not open"), refused.getMessage());
    }

    @Test
    void anInactiveSpaceIsRefused() {
        huddle.setActive(false);

        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                book("RQ-0001", "SP-001", MONDAY, "10:00", "11:00");
            }
        });

        assertTrue(refused.getMessage().contains("not bookable"), refused.getMessage());
    }

    @Test
    void aSpaceWithOneSeatIsRefusedAsTooSmall() {
        StudySpace desk = new StudySpace("SP-002", "Desk", "Library", 1, SpaceType.CLASSROOM,
                true, Arrays.asList(new AvailabilitySlot("SL-0002", AvailabilitySlot.OWNER_SPACE,
                        "SP-002", DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0))));
        manager.getData().addSpace(desk);

        assertThrows(SpaceFullException.class, new Executable() {
            @Override
            public void execute() {
                book("RQ-0001", "SP-002", MONDAY, "10:00", "11:00");
            }
        });
    }

    @Test
    void onlyTheOwnerCanCancel() {
        Reservation booking = book("RQ-0001", "SP-001", MONDAY, "10:00", "11:00");

        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                reservations.cancel(booking.getId(), bilal);
            }
        });
        assertTrue(refused.getMessage().contains("person who booked"), refused.getMessage());

        // Bilal is the other side of the accepted request, and still not the booker.
        assertTrue(booking.isActive());
    }

    @Test
    void isAvailableAgreesWithTheBookingRule() {
        assertTrue(reservations.isAvailable("SP-001", MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0)));

        book("RQ-0001", "SP-001", MONDAY, "10:00", "11:00");

        assertFalse(reservations.isAvailable("SP-001", MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0)));
        assertTrue(reservations.isAvailable("SP-001", MONDAY, LocalTime.of(11, 0), LocalTime.of(12, 0)));
        assertFalse(reservations.isAvailable("SP-001", MONDAY.plusDays(1),
                LocalTime.of(10, 0), LocalTime.of(11, 0)), "closed on Tuesday");
    }

    @Test
    void findAvailableListsOnlyFreeSpacesInCapacityOrder() {
        StudySpace hall = new StudySpace("SP-003", "Hall", "Block C", 30, SpaceType.CLASSROOM,
                true, Arrays.asList(new AvailabilitySlot("SL-0003", AvailabilitySlot.OWNER_SPACE,
                        "SP-003", DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0))));
        manager.getData().addSpace(hall);

        StudySpaceService spaces = new StudySpaceService(manager);
        assertEquals(Arrays.asList("SP-001", "SP-003"),
                idsOf(spaces.findAvailable(MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), 2)));

        book("RQ-0001", "SP-001", MONDAY, "10:00", "11:00");

        assertEquals(Arrays.asList("SP-003"),
                idsOf(spaces.findAvailable(MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), 2)));
    }

    // ------------------------------------------------------------------ helpers

    private static List<String> idsOf(List<StudySpace> spaces) {
        List<String> ids = new ArrayList<>();
        for (StudySpace space : spaces) {
            ids.add(space.getId());
        }
        return ids;
    }

    private Reservation book(String requestId, String spaceId, LocalDate date,
                             String start, String end) {
        return reservations.createReservation(amina, requestId, spaceId, date,
                LocalTime.parse(start), LocalTime.parse(end));
    }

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
