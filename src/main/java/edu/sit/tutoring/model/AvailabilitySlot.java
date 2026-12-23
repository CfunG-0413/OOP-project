package edu.sit.tutoring.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

/** A weekly time window, used by mentors and by study spaces. */
public final class AvailabilitySlot {

    public static final String OWNER_USER = "USER";
    public static final String OWNER_SPACE = "SPACE";

    private final String id;
    private final String ownerType;
    private final String ownerId;
    private final DayOfWeek day;
    private final LocalTime start;
    private final LocalTime end;

    public AvailabilitySlot(String id, String ownerType, String ownerId,
                            DayOfWeek day, LocalTime start, LocalTime end) {
        this.id = ModelChecks.requireText(id, "id");
        this.ownerType = requireOwnerType(ownerType);
        this.ownerId = ModelChecks.requireText(ownerId, "ownerId");
        this.day = Objects.requireNonNull(day, "day");
        this.start = Objects.requireNonNull(start, "start");
        this.end = Objects.requireNonNull(end, "end");
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("start " + start + " must be before end " + end);
        }
    }

    public String getId() {
        return id;
    }

    public String getOwnerType() {
        return ownerType;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public DayOfWeek getDay() {
        return day;
    }

    public LocalTime getStart() {
        return start;
    }

    public LocalTime getEnd() {
        return end;
    }

    /** True when the windows share time on the same day. End to start is not an overlap. */
    public boolean overlaps(AvailabilitySlot other) {
        Objects.requireNonNull(other, "other");
        return day == other.day
                && start.isBefore(other.end)
                && end.isAfter(other.start);
    }

    /** True when this window contains the whole from-to time. */
    public boolean covers(LocalTime from, LocalTime to) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        return !from.isBefore(start) && !to.isAfter(end);
    }

    public boolean isOn(LocalDate date) {
        Objects.requireNonNull(date, "date");
        return day == date.getDayOfWeek();
    }

    public boolean isOwnedBy(String type, String owner) {
        return ownerType.equals(type) && ownerId.equals(owner);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AvailabilitySlot)) {
            return false;
        }
        AvailabilitySlot slot = (AvailabilitySlot) other;
        return id.equals(slot.id)
                && ownerType.equals(slot.ownerType)
                && ownerId.equals(slot.ownerId)
                && day == slot.day
                && start.equals(slot.start)
                && end.equals(slot.end);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, ownerType, ownerId, day, start, end);
    }

    @Override
    public String toString() {
        return id + " " + ownerType + ":" + ownerId + " " + day + " " + start + "-" + end;
    }

    private static String requireOwnerType(String value) {
        if (OWNER_USER.equals(value) || OWNER_SPACE.equals(value)) {
            return value;
        }
        throw new IllegalArgumentException(
                "ownerType must be " + OWNER_USER + " or " + OWNER_SPACE + ", was " + value);
    }
}
