package oopproject.models;

import oopproject.constants.DayOfWeekConstants;
import oopproject.constants.SpaceTypeConstants;
import oopproject.exceptions.DoubleBookingException;
import oopproject.exceptions.SpaceFullException;
import oopproject.interfaces.Reservable;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A reservable SIT space: either a formal classroom or a huddle/study
 * pod.
 *
 * Implements {@link Reservable} so the reservation engine can treat
 * every bookable resource polymorphically. Each space keeps:
 *   - its own weekly availability schedule (day -> list of TimeSlots),
 *   - the reservations already recorded against it,
 *   - and enforces both double-booking and capacity rules.
 *
 * The space type and availability days are stored as String constants
 * (see {@link SpaceTypeConstants} and {@link DayOfWeekConstants}); no
 * enum types are used in the project.
 */
public class StudySpace implements Reservable, Serializable {

    private static final long serialVersionUID = 1L;

    // ---- fully-defined instance variables ----

    /** Stable unique id, e.g. "SPACE-001". */
    private final String spaceId;
    /** Display name, e.g. "Library Huddle Pod A". */
    private String name;
    /** Building / floor / room, e.g. "Block C, 2nd Floor, Room 204". */
    private String location;
    /** CLASSROOM or HUDDLE_STUDY (a SpaceTypeConstants value). */
    private final String type;
    /** Maximum simultaneous occupants. */
    private int capacity;
    /** Whether the administrator has disabled the space. */
    private boolean active;

    /** Weekly availability: day name -> ordered list of TimeSlots. */
    private final Map<String, List<TimeSlot>> availability;
    /** All reservations recorded against this space (active + cancelled). */
    private final List<Reservation> reservations;

    // ---- constructors ----

    public StudySpace(String spaceId, String name, String location,
                      String type, int capacity) {
        if (spaceId == null || spaceId.trim().isEmpty()) {
            throw new IllegalArgumentException("Space id cannot be empty");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be > 0");
        }
        this.spaceId = spaceId.trim();
        this.name = name;
        this.location = location;
        this.type = (type == null) ? SpaceTypeConstants.HUDDLE_STUDY : type;
        this.capacity = capacity;
        this.active = true;
        this.availability = new LinkedHashMap<>();
        for (String d : DayOfWeekConstants.ALL_DAYS) {
            this.availability.put(d, new ArrayList<>());
        }
        this.reservations = new ArrayList<>();
    }

    // ---- basic getters / setters ----

    @Override
    public String getReservableId()   { return spaceId; }

    @Override
    public String getReservableName() { return name; }

    @Override
    public int getCapacity()          { return capacity; }

    public String getSpaceId()        { return spaceId; }
    public String getName()           { return name; }
    public String getLocation()       { return location; }
    public String getType()           { return type; }
    public boolean isActive()         { return active; }

    public void setName(String name)        { this.name = name; }
    public void setLocation(String location){ this.location = location; }
    public void setCapacity(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be > 0");
        }
        this.capacity = capacity;
    }
    public void setActive(boolean active)   { this.active = active; }

    // ---- availability schedule ----

    @Override
    public void addAvailability(String day, TimeSlot slot) {
        if (day == null || !DayOfWeekConstants.isValid(day) || slot == null) return;
        List<TimeSlot> list = availability.get(day);
        // avoid duplicate slots and overlapping additions
        for (TimeSlot existing : list) {
            if (existing.overlaps(slot)) {
                return; // silently skip overlapping availability entries
            }
        }
        list.add(slot);
        Collections.sort(list, (a, b) -> a.getStartTime().compareTo(b.getStartTime()));
    }

    @Override
    public void removeAvailability(String day, TimeSlot slot) {
        if (day == null || !DayOfWeekConstants.isValid(day) || slot == null) return;
        availability.get(day).remove(slot);
    }

    /** Read-only view of all availability slots for a day. */
    public List<TimeSlot> getAvailabilityFor(String day) {
        if (day == null || !DayOfWeekConstants.isValid(day)) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(availability.getOrDefault(day, new ArrayList<>()));
    }

    /** True if the space has at least one availability slot covering the given slot. */
    public boolean offersSlot(TimeSlot slot) {
        if (slot == null) return false;
        for (TimeSlot offered : availability.getOrDefault(slot.getDay(), new ArrayList<>())) {
            if (offered.contains(slot)) {
                return true;
            }
        }
        return false;
    }

    // ---- Reservable implementation ----

    @Override
    public boolean isAvailable(LocalDate date, TimeSlot slot) {
        if (!active) return false;
        if (date == null || slot == null || !date.getDayOfWeek().name().equals(slot.getDay())) return false;
        if (!offersSlot(slot)) return false;
        for (Reservation r : reservations) {
            if (!r.isActive()) continue;
            if (r.getDate().equals(date) && r.getTimeSlot().overlaps(slot)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public Reservation reserve(LocalDate date, TimeSlot slot, List<String> participantIds)
            throws DoubleBookingException, SpaceFullException {
        if (!active) {
            throw new DoubleBookingException(spaceId, "space is disabled by the administrator");
        }
        if (date == null || slot == null) {
            throw new DoubleBookingException(spaceId, "date or slot is null");
        }
        if (!date.getDayOfWeek().name().equals(slot.getDay())) {
            throw new DoubleBookingException(spaceId, "date and weekly slot must have the same weekday");
        }
        if (!offersSlot(slot)) {
            throw new DoubleBookingException(spaceId,
                "slot " + slot + " is not within the weekly availability");
        }
        // double-booking check
        for (Reservation r : reservations) {
            if (!r.isActive()) continue;
            if (r.getDate().equals(date) && r.getTimeSlot().overlaps(slot)) {
                throw new DoubleBookingException(spaceId, r.getTimeSlot() + " on " + r.getDate());
            }
        }
        // capacity check
        int occupants = (participantIds == null) ? 0 : participantIds.size();
        if (occupants > capacity) {
            throw new SpaceFullException(spaceId, capacity, 0);
        }
        String resId = "RES-" + spaceId + "-" + java.util.UUID.randomUUID();
        Reservation reservation = new Reservation(resId, spaceId, date, slot,
                participantIds == null ? new ArrayList<>() : new ArrayList<>(participantIds));
        reservations.add(reservation);
        return reservation;
    }

    @Override
    public boolean cancelReservation(String reservationId) {
        for (Reservation r : reservations) {
            if (r.getReservationId().equals(reservationId)) {
                r.cancel();
                return true;
            }
        }
        return false;
    }

    @Override
    public List<Reservation> getReservations() {
        return Collections.unmodifiableList(reservations);
    }

    /** Only the active (non-cancelled) reservations, newest first. */
    public List<Reservation> getActiveReservations() {
        List<Reservation> out = new ArrayList<>();
        for (Reservation r : reservations) {
            if (r.isActive()) out.add(r);
        }
        return out;
    }

    // ---- identity ----

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StudySpace)) return false;
        return spaceId.equals(((StudySpace) o).spaceId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(spaceId);
    }

    @Override
    public String toString() {
        return spaceId + " | " + name + " (" + type + ", cap=" + capacity + ")";
    }
}
