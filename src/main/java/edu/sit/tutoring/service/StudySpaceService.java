package edu.sit.tutoring.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import edu.sit.tutoring.data.DataManager;
import edu.sit.tutoring.model.AvailabilitySlot;
import edu.sit.tutoring.model.Reservation;
import edu.sit.tutoring.model.StudySpace;
import edu.sit.tutoring.model.SpaceFeatures;
import edu.sit.tutoring.model.SpaceFeatures.Amenity;
import edu.sit.tutoring.model.SpaceFeatures.NoiseLevel;
import edu.sit.tutoring.model.enums.SpaceType;
import edu.sit.tutoring.util.InputValidator;

/** Rules for study spaces and their weekly opening windows. */
public final class StudySpaceService {

    public static final int MIN_CAPACITY = 2;

    private final DataManager manager;

    public StudySpaceService() {
        this(DataManager.getInstance());
    }

    public StudySpaceService(DataManager manager) {
        this.manager = Objects.requireNonNull(manager, "manager");
    }

    public List<StudySpace> listSpaces() {
        List<StudySpace> spaces = new ArrayList<>(manager.getData().getSpaces());
        spaces.sort((left, right) -> left.getName().compareTo(right.getName()));
        return List.copyOf(spaces);
    }

    public StudySpace createSpace(String name, String location, int capacity, SpaceType type) {
        return createSpace(name, location, capacity, type, SpaceFeatures.UNSPECIFIED);
    }

    public StudySpace createSpace(String name, String location, int capacity, SpaceType type,
                                  SpaceFeatures features) {
        StudySpace space = new StudySpace(
                manager.nextId(DataManager.ID_SPACE),
                InputValidator.requireText(name, "Enter the space name."),
                InputValidator.requireText(location, "Enter where the space is."),
                requireCapacity(capacity),
                Objects.requireNonNull(type, "type"),
                true,
                null, features);

        manager.getData().addSpace(space);
        manager.saveSpaces();
        return space;
    }

    public StudySpace updateSpace(StudySpace space, String name, String location,
                                  int capacity, SpaceType type) {
        StudySpace stored = requireStored(space);
        return updateSpace(stored, name, location, capacity, type, stored.getFeatures());
    }

    public StudySpace updateSpace(StudySpace space, String name, String location,
                                  int capacity, SpaceType type, SpaceFeatures features) {
        StudySpace stored = requireStored(space);
        Objects.requireNonNull(features, "features");
        stored.updateDetails(
                InputValidator.requireText(name, "Enter the space name."),
                InputValidator.requireText(location, "Enter where the space is."),
                requireCapacity(capacity),
                Objects.requireNonNull(type, "type"));
        stored.setFeatures(features);
        manager.saveSpaces();
        return stored;
    }

    public StudySpace setActive(StudySpace space, boolean active) {
        StudySpace stored = requireStored(space);
        stored.setActive(active);
        manager.saveSpaces();
        return stored;
    }

    public void removeSpace(StudySpace space) {
        StudySpace stored = requireStored(space);
        for (Reservation reservation : manager.getData().getReservations()) {
            if (reservation.getSpaceId().equals(stored.getId())) {
                throw new IllegalArgumentException(
                        "Reservation " + reservation.getId() + " uses this space. Deactivate it "
                                + "instead of deleting it.");
            }
        }

        manager.getData().removeSpace(stored);
        manager.saveSpaces();
        manager.saveAvailability();
    }

    public List<AvailabilitySlot> listSlotsFor(StudySpace space) {
        Objects.requireNonNull(space, "space");
        List<AvailabilitySlot> slots = new ArrayList<>(space.getSlots());
        slots.sort((left, right) -> {
            if (left.getDay() != right.getDay()) {
                return left.getDay().ordinal() - right.getDay().ordinal();
            }
            return left.getStart().compareTo(right.getStart());
        });
        return List.copyOf(slots);
    }

    public AvailabilitySlot addSlot(StudySpace space, DayOfWeek day, LocalTime start, LocalTime end) {
        Objects.requireNonNull(day, "day");
        requireUsableWindow(start, end);
        StudySpace stored = requireStored(space);

        requireFree(stored, day, start, end);

        AvailabilitySlot slot = new AvailabilitySlot(manager.nextId(DataManager.ID_SLOT),
                AvailabilitySlot.OWNER_SPACE, stored.getId(), day, start, end);
        stored.addSlot(slot);
        manager.saveAvailability();
        return slot;
    }

    public boolean removeSlot(StudySpace space, AvailabilitySlot slot) {
        StudySpace stored = requireStored(space);
        Objects.requireNonNull(slot, "slot");

        if (!stored.getSlots().contains(slot)) {
            return false;
        }
        requireUnused(stored, slot);

        stored.removeSlot(slot);
        manager.saveAvailability();
        return true;
    }

    /** Free spaces for this window, smallest first. */
    public List<StudySpace> findAvailable(LocalDate date, LocalTime start, LocalTime end,
                                          int minCapacity) {
        return findAvailable(date, start, end, minCapacity, Set.of(), null);
    }

    /** Matches all required amenities and the optional noise level, preserving booking rules. */
    public List<StudySpace> findAvailable(LocalDate date, LocalTime start, LocalTime end,
                                          int minCapacity, Set<Amenity> required, NoiseLevel noise) {
        Objects.requireNonNull(required, "required");
        Objects.requireNonNull(date, "date");
        requireUsableWindow(start, end);

        int seats = Math.max(MIN_CAPACITY, minCapacity);
        List<StudySpace> available = new ArrayList<>();
        for (StudySpace space : manager.getData().getSpaces()) {
            if (!space.isActive() || space.getCapacity() < seats) {
                continue;
            }
            if (!space.getFeatures().matches(required, noise) || !space.hasSlotCovering(date, start, end)) {
                continue;
            }
            if (!isBooked(space, date, start, end)) {
                available.add(space);
            }
        }

        available.sort((left, right) -> {
            if (left.getCapacity() != right.getCapacity()) {
                return left.getCapacity() - right.getCapacity();
            }
            return left.getId().compareTo(right.getId());
        });
        return List.copyOf(available);
    }

    /** Adds one window for each weekday in the date range. Returns how many were added. */
    public int addWeekdaySlots(StudySpace space, LocalDate from, LocalDate to,
                               LocalTime start, LocalTime end) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        requireUsableWindow(start, end);

        if (from.isAfter(to)) {
            throw new IllegalArgumentException(
                    "The first date must be on or before the last date.");
        }
        StudySpace stored = requireStored(space);

        Set<DayOfWeek> weekdays = new LinkedHashSet<>();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            if (!isWeekend(date.getDayOfWeek())) {
                weekdays.add(date.getDayOfWeek());
            }
        }

        int added = 0;
        for (DayOfWeek day : weekdays) {
            if (isFree(stored, day, start, end)) {
                stored.addSlot(new AvailabilitySlot(manager.nextId(DataManager.ID_SLOT),
                        AvailabilitySlot.OWNER_SPACE, stored.getId(), day, start, end));
                added++;
            }
        }

        if (added > 0) {
            manager.saveAvailability();
        }
        return added;
    }

    private boolean isBooked(StudySpace space, LocalDate date, LocalTime start, LocalTime end) {
        for (Reservation reservation : manager.getData().getReservations()) {
            if (reservation.isActive()
                    && reservation.getSpaceId().equals(space.getId())
                    && reservation.clashesWith(date, start, end)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isWeekend(DayOfWeek day) {
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

    private StudySpace requireStored(StudySpace space) {
        Objects.requireNonNull(space, "space");
        for (StudySpace stored : manager.getData().getSpaces()) {
            if (stored.getId().equals(space.getId())) {
                return stored;
            }
        }
        throw new IllegalArgumentException("That space is no longer in the list.");
    }

    private static int requireCapacity(int capacity) {
        if (capacity < MIN_CAPACITY) {
            throw new IllegalArgumentException(
                    "A study space needs at least " + MIN_CAPACITY + " seats.");
        }
        return capacity;
    }

    private static void requireUsableWindow(LocalTime start, LocalTime end) {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("The end time must be after the start time.");
        }
    }

    private static void requireFree(StudySpace space, DayOfWeek day,
                                    LocalTime start, LocalTime end) {
        for (AvailabilitySlot existing : space.getSlots()) {
            if (existing.getDay() != day) {
                continue;
            }
            if (existing.getStart().equals(start) && existing.getEnd().equals(end)) {
                throw new IllegalArgumentException("That window is already open for this space.");
            }
            if (existing.getStart().isBefore(end) && existing.getEnd().isAfter(start)) {
                throw new IllegalArgumentException("This window overlaps "
                        + MentorService.describe(existing)
                        + ". Adjust the times so the two do not share a minute.");
            }
        }
    }

    private static boolean isFree(StudySpace space, DayOfWeek day,
                                  LocalTime start, LocalTime end) {
        for (AvailabilitySlot existing : space.getSlots()) {
            if (existing.getDay() == day
                    && existing.getStart().isBefore(end) && existing.getEnd().isAfter(start)) {
                return false;
            }
        }
        return true;
    }

    private void requireUnused(StudySpace space, AvailabilitySlot slot) {
        for (Reservation reservation : manager.getData().getReservations()) {
            if (!reservation.isActive()
                    || !reservation.getSpaceId().equals(space.getId())
                    || reservation.getDate().getDayOfWeek() != slot.getDay()) {
                continue;
            }
            if (slot.covers(reservation.getStart(), reservation.getEnd())) {
                throw new IllegalArgumentException(
                        "Reservation " + reservation.getId() + " is booked in this window. "
                                + "Cancel it before removing the window.");
            }
        }
    }
}
