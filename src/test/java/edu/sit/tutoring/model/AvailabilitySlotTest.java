package edu.sit.tutoring.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import edu.sit.tutoring.model.enums.SpaceType;
import org.junit.jupiter.api.function.Executable;
import java.util.Arrays;

/**
 * Boundary tests for the weekly availability window (blueprint risk R5).
 *
 * <p>Every case uses the same day and the same owner so the only variable is the time
 * arithmetic: if a test fails, the comment tells you which boundary rule broke.
 */
class AvailabilitySlotTest {

    private static final DayOfWeek MONDAY = DayOfWeek.MONDAY;

    private static AvailabilitySlot slot(String id, String start, String end) {
        return new AvailabilitySlot(id, AvailabilitySlot.OWNER_USER, "U-0001", MONDAY,
                LocalTime.parse(start), LocalTime.parse(end));
    }

    @Test
    @DisplayName("09:00-10:00 and 10:00-11:00 are adjacent, not overlapping")
    void adjacentSlotsDoNotOverlap() {
        AvailabilitySlot morning = slot("SL-0001", "09:00", "10:00");
        AvailabilitySlot next = slot("SL-0002", "10:00", "11:00");

        assertFalse(morning.overlaps(next), "back-to-back windows must both be bookable");
        assertFalse(next.overlaps(morning), "the rule must hold in both directions");
    }

    @Test
    @DisplayName("A one-minute overlap is still an overlap")
    void oneMinuteOverlapIsDetected() {
        AvailabilitySlot first = slot("SL-0001", "09:00", "10:00");
        AvailabilitySlot second = slot("SL-0002", "09:59", "11:00");

        assertTrue(first.overlaps(second));
        assertTrue(second.overlaps(first));
    }

    @Test
    @DisplayName("Two identical windows overlap")
    void identicalSlotsOverlap() {
        AvailabilitySlot first = slot("SL-0001", "09:00", "11:00");
        AvailabilitySlot second = slot("SL-0002", "09:00", "11:00");

        assertTrue(first.overlaps(second));
    }

    @Test
    @DisplayName("A wider window overlaps the shorter one it contains")
    void containingSlotOverlaps() {
        AvailabilitySlot wide = slot("SL-0001", "09:00", "12:00");
        AvailabilitySlot narrow = slot("SL-0002", "10:00", "11:00");

        assertTrue(wide.overlaps(narrow));
        assertTrue(narrow.overlaps(wide), "containment must be detected from both sides");
    }

    @Test
    @DisplayName("The same times on a different day do not overlap")
    void differentDayDoesNotOverlap() {
        AvailabilitySlot monday = slot("SL-0001", "09:00", "11:00");
        AvailabilitySlot tuesday = new AvailabilitySlot("SL-0002", AvailabilitySlot.OWNER_USER,
                "U-0001", DayOfWeek.TUESDAY, LocalTime.parse("09:00"), LocalTime.parse("11:00"));

        assertFalse(monday.overlaps(tuesday));
    }

    @Test
    @DisplayName("A window that ends before it starts cannot be constructed")
    void reversedWindowIsRejected() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                slot("SL-0001", "11:00", "09:00");
            }
        });

        assertTrue(error.getMessage().contains("must be before"));
    }

    @Test
    @DisplayName("A zero-length window is rejected as well")
    void emptyWindowIsRejected() {
        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                slot("SL-0001", "09:00", "09:00");
            }
        });
    }

    @Test
    @DisplayName("A space is open only when one window covers the whole booking")
    void spaceSlotMustCoverTheWholeBooking() {
        StudySpace room = new StudySpace("SP-001", "B2-14", "Block B, level 2", 6,
                SpaceType.CLASSROOM, true,
                Arrays.asList(slot("SL-0009", "09:00", "12:00")));

        LocalDate monday = LocalDate.of(2026, 11, 30);
        LocalDate tuesday = monday.plusDays(1);

        assertTrue(room.hasSlotCovering(monday, LocalTime.parse("09:00"), LocalTime.parse("10:00")));
        assertTrue(room.hasSlotCovering(monday, LocalTime.parse("09:00"), LocalTime.parse("12:00")),
                "the exact window is covered too");
        assertFalse(room.hasSlotCovering(monday, LocalTime.parse("09:00"), LocalTime.parse("12:30")),
                "a booking running past closing time is refused");
        assertFalse(room.hasSlotCovering(tuesday, LocalTime.parse("09:00"), LocalTime.parse("10:00")),
                "the window is weekly, so another weekday is not covered");
    }

    @Test
    @DisplayName("Slots with the same row data are equal and hash alike")
    void equalSlotsShareHashCode() {
        AvailabilitySlot first = slot("SL-0001", "09:00", "10:00");
        AvailabilitySlot same = slot("SL-0001", "09:00", "10:00");
        AvailabilitySlot differentId = slot("SL-0002", "09:00", "10:00");

        assertEquals(first, same);
        assertEquals(first.hashCode(), same.hashCode());
        assertFalse(first.equals(differentId));
    }
}
