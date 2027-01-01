package edu.sit.tutoring.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.sit.tutoring.data.DataManager;
import edu.sit.tutoring.data.DataPaths;
import edu.sit.tutoring.model.AvailabilitySlot;
import edu.sit.tutoring.model.Reservation;
import edu.sit.tutoring.model.StudySpace;
import edu.sit.tutoring.model.SpaceFeatures;
import edu.sit.tutoring.model.SpaceFeatures.Amenity;
import edu.sit.tutoring.model.SpaceFeatures.NoiseLevel;
import edu.sit.tutoring.model.enums.ReservationStatus;
import edu.sit.tutoring.model.enums.SpaceType;
import org.junit.jupiter.api.function.Executable;
import java.nio.file.DirectoryStream;

/**
 * Spaces and their bookable windows (FR-12–FR-14).
 *
 * <p>The two rules this day is judged on are here: a space that a reservation names is never
 * deleted, and a window an active booking sits inside is never removed. Both refusals are
 * about keeping history readable, not about tidiness.
 */
class StudySpaceServiceTest {

    private static final Path ROOT = Path.of("target", "test-data", "StudySpaceServiceTest");
    private static final LocalTime NINE = LocalTime.of(9, 0);
    private static final LocalTime TEN = LocalTime.of(10, 0);
    private static final LocalTime ELEVEN = LocalTime.of(11, 0);
    private static final LocalTime NOON = LocalTime.of(12, 0);
    private static final LocalTime SEVENTEEN = LocalTime.of(17, 0);

    /** 2026-12-07 is a Monday, which keeps the weekday arithmetic in the tests obvious. */
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);

    private DataManager manager;
    private StudySpaceService spaces;

    @BeforeEach
    void freshStore() throws IOException {
        deleteQuietly(ROOT);
        manager = new DataManager(new DataPaths(ROOT));
        manager.loadAll();
        spaces = new StudySpaceService(manager);
    }

    @AfterEach
    void cleanUp() throws IOException {
        deleteQuietly(ROOT);
    }

    // ------------------------------------------------------------------ spaces

    @Test
    void aNewSpaceGetsTheShortSpaceIdAndSurvivesARestart() {
        StudySpace space = spaces.createSpace("Huddle 2", "Block A, level 3", 4,
                SpaceType.HUDDLE_SPACE);

        assertEquals("SP-001", space.getId(), "spaces use three digits (blueprint 4.3)");
        assertTrue(space.isActive(), "a new space is bookable straight away");

        StudySpace reloaded = reopenedStore().getData().getSpaces().get(0);
        assertEquals("Huddle 2", reloaded.getName());
        assertEquals(4, reloaded.getCapacity());
        assertEquals(SpaceType.HUDDLE_SPACE, reloaded.getType());
    }

    @Test
    void aSpaceWithFewerThanTwoSeatsIsRefused() {
        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                spaces.createSpace("Desk 9", "Library", 1, SpaceType.CLASSROOM);
            }
        });

        assertTrue(refused.getMessage().contains("at least 2"), refused.getMessage());
        assertTrue(manager.getData().getSpaces().isEmpty(), "a refusal stores nothing");
    }

    @Test
    void anUpdateChangesEveryDetailAndPersists() {
        StudySpace space = spaces.createSpace("Huddle 2", "Block A", 4, SpaceType.HUDDLE_SPACE);

        spaces.updateSpace(space, "Huddle 3", "Block B", 6, SpaceType.CLASSROOM);

        assertEquals("Huddle 3", space.getName());
        assertEquals(6, space.getCapacity());

        StudySpace reloaded = reopenedStore().getData().getSpaces().get(0);
        assertEquals("Block B", reloaded.getLocation());
        assertEquals(SpaceType.CLASSROOM, reloaded.getType());
    }

    @Test
    void aSpaceWithAReservationIsDeactivatedRatherThanDeleted() {
        StudySpace space = spaces.createSpace("Huddle 2", "Block A", 4, SpaceType.HUDDLE_SPACE);
        manager.getData().addReservation(reservation("RS-0001", space.getId(), MONDAY,
                TEN, ELEVEN, ReservationStatus.ACTIVE));

        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                spaces.removeSpace(space);
            }
        });

        assertTrue(refused.getMessage().contains("Deactivate"), refused.getMessage());
        assertEquals(1, spaces.listSpaces().size());

        spaces.setActive(space, false);
        assertFalse(space.isActive());
        assertEquals(1, spaces.listSpaces().size(), "a retired space stays in the admin list");
    }

    @Test
    void anUnusedSpaceIsRemovedFromMemoryAndFromTheFile() throws IOException {
        StudySpace space = spaces.createSpace("Huddle 2", "Block A", 4, SpaceType.HUDDLE_SPACE);

        spaces.removeSpace(space);

        assertTrue(spaces.listSpaces().isEmpty());
        assertFalse(Files.readString(new DataPaths(ROOT).spacesFile()).contains("Huddle 2"));
    }

    // ------------------------------------------------------------------ windows

    @Test
    void overlapIsRefusedAndAdjacentWindowsAreAccepted() {
        StudySpace space = spaces.createSpace("Huddle 2", "Block A", 4, SpaceType.HUDDLE_SPACE);
        spaces.addSlot(space, DayOfWeek.MONDAY, NINE, TEN);

        IllegalArgumentException overlap = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                spaces.addSlot(space, DayOfWeek.MONDAY,
                        LocalTime.of(9, 30), LocalTime.of(10, 30));
            }
        });
        assertTrue(overlap.getMessage().contains("overlaps"), overlap.getMessage());

        spaces.addSlot(space, DayOfWeek.MONDAY, TEN, ELEVEN);

        assertEquals(2, spaces.listSlotsFor(space).size());
    }

    @Test
    void aDuplicateWindowIsRefused() {
        StudySpace space = spaces.createSpace("Huddle 2", "Block A", 4, SpaceType.HUDDLE_SPACE);
        spaces.addSlot(space, DayOfWeek.TUESDAY, NINE, TEN);

        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                spaces.addSlot(space, DayOfWeek.TUESDAY, NINE, TEN);
            }
        });

        assertTrue(refused.getMessage().contains("already"), refused.getMessage());
    }

    @Test
    void aBulkWeekdayAddCreatesFiveWindowsAndASecondRunAddsNothing() {
        StudySpace space = spaces.createSpace("Huddle 2", "Block A", 4, SpaceType.HUDDLE_SPACE);

        int added = spaces.addWeekdaySlots(space, MONDAY, MONDAY.plusDays(6), NINE, SEVENTEEN);

        assertEquals(5, added, "Monday to Friday is five windows, the weekend is skipped");
        assertEquals(5, spaces.listSlotsFor(space).size());
        assertEquals(5, reopenedStore().getData().getSpaces().get(0).getSlots().size(),
                "the windows are on disk");

        assertEquals(0, spaces.addWeekdaySlots(space, MONDAY, MONDAY.plusDays(6), NINE, SEVENTEEN));
    }

    @Test
    void aBulkAddOverAReversedRangeIsRefused() {
        StudySpace space = spaces.createSpace("Huddle 2", "Block A", 4, SpaceType.HUDDLE_SPACE);

        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                spaces.addWeekdaySlots(space, MONDAY, MONDAY.minusDays(1), NINE, SEVENTEEN);
            }
        });

        assertTrue(refused.getMessage().contains("on or before"), refused.getMessage());
        assertTrue(spaces.listSlotsFor(space).isEmpty());
    }

    @Test
    void aWindowWithAnActiveReservationCannotBeRemoved() {
        StudySpace space = spaces.createSpace("Huddle 2", "Block A", 4, SpaceType.HUDDLE_SPACE);
        AvailabilitySlot window = spaces.addSlot(space, DayOfWeek.MONDAY, NINE, NOON);
        Reservation booking = reservation("RS-0001", space.getId(), MONDAY,
                TEN, ELEVEN, ReservationStatus.ACTIVE);
        manager.getData().addReservation(booking);

        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                spaces.removeSlot(space, window);
            }
        });
        assertTrue(refused.getMessage().contains("Reservation"), refused.getMessage());

        booking.cancel();
        assertTrue(spaces.removeSlot(space, window),
                "a cancelled booking is history, not a reason to keep the window");
    }

    @Test
    void removingAWindowThatIsNotThereReportsItInsteadOfPretending() {
        StudySpace space = spaces.createSpace("Huddle 2", "Block A", 4, SpaceType.HUDDLE_SPACE);
        AvailabilitySlot window = spaces.addSlot(space, DayOfWeek.FRIDAY, NINE, TEN);

        assertTrue(spaces.removeSlot(space, window));
        assertFalse(spaces.removeSlot(space, window));
    }

    @Test
    void facilitiesPersistAndAreCombinedWithExistingBookingRules() {
        SpaceFeatures quiet = new SpaceFeatures(Set.of(Amenity.WHITEBOARD, Amenity.WIFI),
                NoiseLevel.QUIET, "Markers, including \"blue\"");
        StudySpace room = spaces.createSpace("Quiet", "Block A", 4, SpaceType.HUDDLE_SPACE, quiet);
        StudySpace other = spaces.createSpace("Other", "Block B", 6, SpaceType.CLASSROOM,
                new SpaceFeatures(Set.of(Amenity.PROJECTOR, Amenity.WIFI), NoiseLevel.MODERATE, ""));
        spaces.addSlot(room, DayOfWeek.MONDAY, NINE, NOON);
        spaces.addSlot(other, DayOfWeek.MONDAY, NINE, NOON);
        assertEquals(2, spaces.findAvailable(MONDAY, TEN, ELEVEN, 2).size());
        assertEquals(List.of(room), spaces.findAvailable(MONDAY, TEN, ELEVEN, 2,
                Set.of(Amenity.WHITEBOARD, Amenity.WIFI), NoiseLevel.QUIET));
        assertTrue(spaces.findAvailable(MONDAY, TEN, ELEVEN, 2,
                Set.of(Amenity.WHITEBOARD, Amenity.PROJECTOR), null).isEmpty());
        assertTrue(spaces.findAvailable(MONDAY, TEN, ELEVEN, 5,
                Set.of(Amenity.WHITEBOARD), null).isEmpty());
        assertTrue(spaces.findAvailable(MONDAY, TEN, ELEVEN, 2,
                Set.of(Amenity.WHITEBOARD), NoiseLevel.MODERATE).isEmpty());
        assertEquals(quiet, reopenedStore().getData().getSpaces().get(0).getFeatures());
        spaces.updateSpace(room, room.getName(), room.getLocation(), room.getCapacity(), room.getType(),
                new SpaceFeatures(Set.of(Amenity.WHITEBOARD), NoiseLevel.QUIET, "New note"));
        assertEquals("New note", reopenedStore().getData().getSpaces().get(0).getFeatures().conditionNote());
        assertTrue(spaces.findAvailable(MONDAY, TEN, ELEVEN, 2,
                Set.of(Amenity.WHITEBOARD, Amenity.WIFI), null).isEmpty());
        manager.getData().addReservation(reservation("RS-0001", room.getId(), MONDAY,
                TEN, ELEVEN, ReservationStatus.ACTIVE));
        assertTrue(spaces.findAvailable(MONDAY, TEN, ELEVEN, 2,
                Set.of(Amenity.WHITEBOARD), null).isEmpty());
        spaces.setActive(other, false);
        assertTrue(spaces.findAvailable(MONDAY, TEN, ELEVEN, 2,
                Set.of(Amenity.PROJECTOR), null).isEmpty());
    }

    @Test
    void legacyRoomCsvLoadsAndMigratesWithoutLosingOpeningWindows() throws IOException {
        DataPaths paths = new DataPaths(ROOT);
        Files.writeString(paths.spacesFile(),
                "id,name,location,capacity,type,active\nSP-001,Legacy,Block A,4,CLASSROOM,true\n");
        manager.loadAll();
        StudySpace legacy = manager.getData().getSpaces().get(0);
        assertEquals(SpaceFeatures.UNSPECIFIED, legacy.getFeatures());
        spaces.addSlot(legacy, DayOfWeek.MONDAY, NINE, NOON);
        assertEquals(List.of(legacy), spaces.findAvailable(MONDAY, TEN, ELEVEN, 2));
        assertTrue(spaces.findAvailable(MONDAY, TEN, ELEVEN, 2,
                Set.of(Amenity.WHITEBOARD), null).isEmpty());
        spaces.updateSpace(legacy, "Legacy", "Block A", 4, SpaceType.CLASSROOM,
                new SpaceFeatures(Set.of(Amenity.WHITEBOARD), NoiseLevel.QUIET, "Clean"));
        StudySpace reloaded = reopenedStore().getData().getSpaces().get(0);
        assertEquals("SP-001", reloaded.getId());
        assertEquals(1, reloaded.getSlots().size());
        assertEquals(Set.of(Amenity.WHITEBOARD), reloaded.getFeatures().amenities());
    }

    // ------------------------------------------------------------------ helpers

    private static Reservation reservation(String id, String spaceId, LocalDate date,
                                           LocalTime start, LocalTime end,
                                           ReservationStatus status) {
        return new Reservation(id, "RQ-0001", spaceId, "U-0001", date, start, end,
                status, LocalDate.of(2026, 12, 1));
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
