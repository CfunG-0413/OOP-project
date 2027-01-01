package edu.sit.tutoring.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import edu.sit.tutoring.model.enums.SpaceType;

/** A bookable study space and its weekly opening windows. */
public final class StudySpace {

    private final String id;
    private String name;
    private String location;
    private int capacity;
    private SpaceType type;
    private boolean active;
    private String materials;
    private final List<AvailabilitySlot> slots = new ArrayList<>();

    public StudySpace(String id, String name, String location, int capacity,
                      SpaceType type, boolean active, List<AvailabilitySlot> slots) {
        this(id, name, location, capacity, type, active, slots, "");
    }

    public StudySpace(String id, String name, String location, int capacity,
                      SpaceType type, boolean active, List<AvailabilitySlot> slots,
                      String materials) {
        this.id = ModelChecks.requireText(id, "id");
        this.name = ModelChecks.requireText(name, "name");
        this.location = ModelChecks.requireText(location, "location");
        this.capacity = ModelChecks.requirePositive(capacity, "capacity");
        this.type = Objects.requireNonNull(type, "type");
        this.active = active;
        this.materials = materials == null ? "" : materials.trim();
        if (slots != null) {
            for (AvailabilitySlot slot : slots) {
                this.slots.add(Objects.requireNonNull(slot, "slots entry"));
            }
        }
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getLocation() {
        return location;
    }

    public int getCapacity() {
        return capacity;
    }

    public SpaceType getType() {
        return type;
    }

    public boolean isActive() {
        return active;
    }

    /** What study or learning materials are kept in this space. */
    public String getMaterials() {
        return materials;
    }

    public void updateDetails(String newName, String newLocation, int newCapacity, SpaceType newType) {
        updateDetails(newName, newLocation, newCapacity, newType, materials);
    }

    public void updateDetails(String newName, String newLocation, int newCapacity,
                              SpaceType newType, String newMaterials) {
        this.name = ModelChecks.requireText(newName, "name");
        this.location = ModelChecks.requireText(newLocation, "location");
        this.capacity = ModelChecks.requirePositive(newCapacity, "capacity");
        this.type = Objects.requireNonNull(newType, "type");
        this.materials = newMaterials == null ? "" : newMaterials.trim();
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public List<AvailabilitySlot> getSlots() {
        return Collections.unmodifiableList(slots);
    }

    public void addSlot(AvailabilitySlot slot) {
        slots.add(Objects.requireNonNull(slot, "slot"));
    }

    public void removeSlot(AvailabilitySlot slot) {
        slots.remove(slot);
    }

    /** True when at least one weekly window covers this date and time. */
    public boolean hasSlotCovering(LocalDate date, LocalTime start, LocalTime end) {
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        for (AvailabilitySlot slot : slots) {
            if (slot.isOn(date) && slot.covers(start, end)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String toString() {
        return id + " " + name + " (" + location + ", " + capacity + " seats, " + type
                + (materials.isBlank() ? "" : ", " + materials) + ")";
    }
}
