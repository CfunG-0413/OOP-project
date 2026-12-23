package edu.sit.tutoring.service;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import edu.sit.tutoring.data.DataManager;
import edu.sit.tutoring.model.AvailabilitySlot;
import edu.sit.tutoring.model.PeerMentor;

/** Rules for a mentor's weekly availability windows. */
public final class MentorService {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final DataManager manager;

    public MentorService() {
        this(DataManager.getInstance());
    }

    public MentorService(DataManager manager) {
        this.manager = Objects.requireNonNull(manager, "manager");
    }

    public void addSlot(PeerMentor mentor, AvailabilitySlot slot) {
        Objects.requireNonNull(mentor, "mentor");
        Objects.requireNonNull(slot, "slot");

        if (!slot.isOwnedBy(AvailabilitySlot.OWNER_USER, mentor.getId())) {
            throw new IllegalArgumentException(
                    "This window belongs to another owner (" + slot.getOwnerType()
                            + ":" + slot.getOwnerId() + ").");
        }

        for (AvailabilitySlot existing : mentor.getAvailability()) {
            if (sameWindow(existing, slot)) {
                throw new IllegalArgumentException("That window is already in your availability.");
            }
            if (existing.overlaps(slot)) {
                throw new IllegalArgumentException(
                        "This window overlaps " + describe(existing)
                                + ". Adjust the times so the two do not share a minute.");
            }
        }

        mentor.addAvailability(slot);
        manager.saveAvailability();
    }

    public AvailabilitySlot addSlot(PeerMentor mentor, DayOfWeek day, LocalTime start, LocalTime end) {
        Objects.requireNonNull(mentor, "mentor");
        AvailabilitySlot slot = newSlot(manager.nextId(DataManager.ID_SLOT),
                mentor.getId(), day, start, end);
        addSlot(mentor, slot);
        return slot;
    }

    public boolean removeSlot(PeerMentor mentor, AvailabilitySlot slot) {
        Objects.requireNonNull(mentor, "mentor");
        Objects.requireNonNull(slot, "slot");
        if (!mentor.getAvailability().contains(slot)) {
            return false;
        }
        mentor.removeAvailability(slot);
        manager.saveAvailability();
        return true;
    }

    /** The mentor's windows sorted from Monday to Sunday. */
    public List<AvailabilitySlot> listSlots(PeerMentor mentor) {
        Objects.requireNonNull(mentor, "mentor");
        List<AvailabilitySlot> sorted = new ArrayList<>(mentor.getAvailability());
        sorted.sort((left, right) -> {
            if (left.getDay() != right.getDay()) {
                return left.getDay().ordinal() - right.getDay().ordinal();
            }
            return left.getStart().compareTo(right.getStart());
        });
        return List.copyOf(sorted);
    }

    /** Reads a window like this: Monday 09:00–10:00. */
    public static String describe(AvailabilitySlot slot) {
        Objects.requireNonNull(slot, "slot");
        return titleCase(slot.getDay()) + " "
                + slot.getStart().format(TIME) + "–" + slot.getEnd().format(TIME);
    }

    private static boolean sameWindow(AvailabilitySlot first, AvailabilitySlot second) {
        return first.getDay() == second.getDay()
                && first.getStart().equals(second.getStart())
                && first.getEnd().equals(second.getEnd());
    }

    private static String titleCase(DayOfWeek day) {
        String lower = day.name().toLowerCase();
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    public static AvailabilitySlot newSlot(String id, String mentorId,
                                           DayOfWeek day, LocalTime start, LocalTime end) {
        return new AvailabilitySlot(id, AvailabilitySlot.OWNER_USER, mentorId, day, start, end);
    }
}
