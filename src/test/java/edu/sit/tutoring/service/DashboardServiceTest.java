package edu.sit.tutoring.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
import edu.sit.tutoring.model.Subject;
import edu.sit.tutoring.model.TutoringRequest;
import edu.sit.tutoring.model.enums.RequestStatus;
import edu.sit.tutoring.model.enums.ReservationStatus;
import edu.sit.tutoring.model.enums.SpaceType;
import java.util.ArrayList;
import java.util.Arrays;
import java.nio.file.DirectoryStream;

/**
 * The dashboard numbers (D17) must match the fixture exactly, and a brand-new account must
 * see empty states rather than a wall of zeroes.
 */
class DashboardServiceTest {

    private static final Path ROOT = Path.of("target", "test-data", "DashboardServiceTest");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);
    private static final LocalDate JOINED = LocalDate.of(2026, 12, 1);

    private DataManager manager;
    private DashboardService dashboard;
    private Student amina;
    private PeerMentor bilal;

    @BeforeEach
    void freshStore() throws IOException {
        deleteQuietly(ROOT);
        manager = new DataManager(new DataPaths(ROOT));
        manager.loadAll();

        manager.getData().addSubject(new Subject("CS102", "Databases"));
        manager.getData().addSubject(new Subject("MA201", "Discrete Mathematics"));

        amina = new Student("U-0001", "Amina Yusuf", "amina", "amina@student.sit.edu",
                "salt", "hash", true, JOINED, "BSc Computing", 2,
                Arrays.asList("MA201"), Arrays.asList("CS102"));
        bilal = new PeerMentor("U-0002", "Bilal Khan", "bilal", "bilal@student.sit.edu",
                "salt", "hash", true, JOINED, Arrays.asList("CS102"),
                Arrays.asList(new AvailabilitySlot("SL-0001", AvailabilitySlot.OWNER_USER, "U-0002",
                        DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0))));
        manager.getData().addUser(amina);
        manager.getData().addUser(bilal);

        manager.getData().addSpace(new StudySpace("SP-001", "Huddle 2", "Block A", 4,
                SpaceType.HUDDLE_SPACE, true,
                Arrays.asList(new AvailabilitySlot("SL-0002", AvailabilitySlot.OWNER_SPACE, "SP-001",
                        DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0)))));

        manager.getData().addRequest(new TutoringRequest("RQ-0001", "U-0001", "U-0002",
                "CS102", "", RequestStatus.ACCEPTED, JOINED, TODAY));
        manager.getData().addRequest(new TutoringRequest("RQ-0002", "U-0001", "U-0002",
                "MA201", "", RequestStatus.PENDING, TODAY, null));
        manager.getData().addReservation(new Reservation("RS-0001", "RQ-0001", "SP-001",
                "U-0001", TODAY, LocalTime.of(10, 0), LocalTime.of(11, 0),
                ReservationStatus.ACTIVE, JOINED));
        manager.saveAll();

        dashboard = new DashboardService(manager, Clock.fixed(
                TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault()));
    }

    @AfterEach
    void cleanUp() throws IOException {
        deleteQuietly(ROOT);
    }

    @Test
    void theStudentCardsCountWhatTheFixtureHolds() {
        List<DashboardService.Card> cards = dashboard.cardsFor(amina);

        assertEquals(Arrays.asList("1", "1", "1", "1"), values(cards),
                "one pending sent, one accepted, one upcoming booking, one learn subject");
    }

    @Test
    void theMentorCardsCountIncomingRequestsAndWindows() {
        List<DashboardService.Card> cards = dashboard.cardsFor(bilal);

        assertEquals(Arrays.asList("1", "1", "1", "1", "1"), values(cards),
                "one pending received, one accepted, one session, one subject, one window");
    }

    @Test
    void theAdminCardsCountTheWholeStore() {
        List<DashboardService.Card> cards = dashboard.cardsFor(
                new edu.sit.tutoring.model.Administrator("U-0003", "Chen Wei", "chen",
                        "chen@sit.edu.sg", "salt", "hash", true, JOINED, "Registrar"));

        assertEquals(Arrays.asList("2", "2", "1", "1"), values(cards),
                "accounts, subjects, open spaces, active bookings");
        assertEquals("2 active", cards.get(0).hint());
    }

    @Test
    void aBrandNewAccountSeesEmptyStatesNotZeroes() {
        Student fresh = new Student("U-0004", "Zara Idris", "zara", "zara@student.sit.edu",
                "salt", "hash", true, JOINED, "BSc IT", 1, Arrays.asList(), Arrays.asList());

        List<DashboardService.Card> cards = dashboard.cardsFor(fresh);

        assertEquals(Arrays.asList("None yet", "None yet", "None yet", "None yet"), values(cards));
    }

    private static List<String> values(List<DashboardService.Card> cards) {
        List<String> values = new ArrayList<>();
        for (DashboardService.Card card : cards) {
            values.add(card.value());
        }
        return values;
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
