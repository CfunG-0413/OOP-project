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
import edu.sit.tutoring.model.Student;
import edu.sit.tutoring.model.Subject;
import edu.sit.tutoring.util.MatchResult;
import org.junit.jupiter.api.function.Executable;
import java.util.ArrayList;
import java.util.Arrays;
import java.nio.file.DirectoryStream;

/**
 * Matching (D13): only eligible people appear, the order is total (so two runs agree), and
 * every row carries a reason a reader can check.
 */
class MatchingServiceTest {

    private static final Path ROOT = Path.of("target", "test-data", "MatchingServiceTest");
    private static final LocalDate JOINED = LocalDate.of(2026, 12, 1);
    private static final DayOfWeek MONDAY = DayOfWeek.MONDAY;

    private DataManager manager;
    private MatchingService matching;
    private Student amina;

    @BeforeEach
    void freshStore() throws IOException {
        deleteQuietly(ROOT);
        manager = new DataManager(new DataPaths(ROOT));
        manager.loadAll();
        manager.getData().addSubject(new Subject("CS102", "Databases"));

        amina = new Student("U-0001", "Amina Yusuf", "amina", "amina@student.sit.edu",
                "salt", "hash", true, JOINED, "BSc Computing", 2,
                Arrays.asList("MA201"), Arrays.asList("CS102"));
        manager.getData().addUser(amina);

        // Bilal: covers 09:00–17:00, so his window starts before the asked start (+1).
        manager.getData().addUser(mentor("U-0002", "Bilal Khan", "bilal", true,
                Arrays.asList("CS102"), Arrays.asList(slot("SL-0001", "U-0002", MONDAY, "09:00", "17:00"))));
        // Chen: covers exactly 10:00–11:00, no earlier-start bonus.
        manager.getData().addUser(mentor("U-0003", "Chen Wei", "chen", true,
                Arrays.asList("CS102"), Arrays.asList(slot("SL-0002", "U-0003", MONDAY, "10:00", "11:00"))));
        // Devi: teaches the subject but not on Monday.
        manager.getData().addUser(mentor("U-0004", "Devi Nair", "devi", true,
                Arrays.asList("CS102"), Arrays.asList(slot("SL-0003", "U-0004", DayOfWeek.FRIDAY, "09:00", "17:00"))));
        // Farid: deactivated, so never an answer.
        manager.getData().addUser(mentor("U-0005", "Farid Osman", "farid", false,
                Arrays.asList("CS102"), Arrays.asList(slot("SL-0004", "U-0005", MONDAY, "09:00", "17:00"))));
        manager.saveUsers();

        matching = new MatchingService(manager);
    }

    @AfterEach
    void cleanUp() throws IOException {
        deleteQuietly(ROOT);
    }

    @Test
    void onlyMentorsWhoTeachTheSubjectOnThatDayAppear() {
        List<String> names = fullNames(matching.findMatches("CS102", MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0)));

        assertEquals(Arrays.asList("Bilal Khan", "Chen Wei"), names);
    }

    @Test
    void theOrderIsByScoreThenIdAndIsReproducible() {
        List<MatchResult> first = matching.findMatches("CS102", MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0));
        List<MatchResult> second = matching.findMatches("CS102", MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0));

        assertEquals(first, second, "the same query must give the same answer");
        assertEquals(6, first.get(0).score(), "subject 3 + day 2 + earlier start 1");
        assertEquals(6, first.get(1).score(),
                "a window that starts exactly at the asked time also counts as earlier");
        assertEquals("U-0002", first.get(0).userId());
    }

    @Test
    void everyResultExplainsItself() {
        MatchResult best = matching.findMatches("CS102", MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0)).get(0);

        assertTrue(best.reason().contains("CS102"), best.reason());
        assertTrue(best.reason().contains("Monday 09:00–17:00"), best.reason());
        assertTrue(best.reason().contains("covers 10:00–11:00"), best.reason());
    }

    @Test
    void aDeactivatedMentorIsNeverAnAnswer() {
        boolean farid = false;
        for (MatchResult result : matching.findMatches("CS102", null, null, null)) {
            if (result.fullName().equals("Farid Osman")) {
                farid = true;
            }
        }

        assertEquals(false, farid);
    }

    @Test
    void aWindowNobodyCoversGivesAnEmptyList() {
        assertTrue(matching.findMatches("CS102", MONDAY,
                LocalTime.of(20, 0), LocalTime.of(21, 0)).isEmpty());
    }

    @Test
    void withoutAWindowTheSubjectAloneDecides() {
        List<String> names = fullNames(matching.findMatches("CS102", null, null, null));

        assertEquals(Arrays.asList("Bilal Khan", "Chen Wei", "Devi Nair"), names);
    }

    @Test
    void aSubjectOutsideTheCatalogueIsRefused() {
        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                matching.findMatches("CS999", null, null, null);
            }
        });
    }

    @Test
    void partnerSearchFindsStudentsWhoTeachTheSubjectAndSkipsYourself() {
        manager.getData().addUser(new Student("U-0006", "Zara Idris", "zara",
                "zara@student.sit.edu", "salt", "hash", true, JOINED, "BSc IT", 1,
                Arrays.asList("CS102", "MA201"), Arrays.asList()));

        List<MatchResult> partners = matching.findPartnerMatches(amina, "CS102");

        assertEquals(1, partners.size());
        assertEquals("Zara Idris", partners.get(0).fullName());
        assertEquals(4, partners.get(0).score(), "subject 3 + one shared taught subject");
        assertTrue(partners.get(0).reason().contains("in common"), partners.get(0).reason());
    }

    // ------------------------------------------------------------------ helpers

    private static PeerMentor mentor(String id, String name, String username, boolean active,
                                     List<String> subjects, List<AvailabilitySlot> slots) {
        return new PeerMentor(id, name, username, username + "@student.sit.edu",
                "salt", "hash", active, JOINED, subjects, slots);
    }

    private static AvailabilitySlot slot(String id, String ownerId, DayOfWeek day,
                                         String start, String end) {
        return new AvailabilitySlot(id, AvailabilitySlot.OWNER_USER, ownerId, day,
                LocalTime.parse(start), LocalTime.parse(end));
    }

    private static void deleteQuietly(Path folder) throws IOException {
        deleteTree(folder);
    }


    private static List<String> fullNames(List<MatchResult> results) {
        List<String> names = new ArrayList<>();
        for (MatchResult result : results) {
            names.add(result.fullName());
        }
        return names;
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
