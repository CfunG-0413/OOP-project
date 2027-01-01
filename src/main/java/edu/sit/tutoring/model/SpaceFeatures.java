package edu.sit.tutoring.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Confirmed room facilities and information maintained by an administrator. */
public record SpaceFeatures(Set<Amenity> amenities, NoiseLevel noiseLevel, String conditionNote) {
    public enum Amenity {
        WHITEBOARD("Whiteboard"), PROJECTOR("Projector"), POWER_OUTLETS("Power outlets"), WIFI("Wi-Fi");

        private final String label;
        Amenity(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    public enum NoiseLevel {
        UNKNOWN("Not specified"), QUIET("Quiet"), MODERATE("Moderate"), LIVELY("Lively");

        private final String label;
        NoiseLevel(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    public static final SpaceFeatures UNSPECIFIED =
            new SpaceFeatures(Set.of(), NoiseLevel.UNKNOWN, "");

    public SpaceFeatures {
        Objects.requireNonNull(amenities, "amenities");
        amenities = Collections.unmodifiableSet(amenities.isEmpty()
                ? EnumSet.noneOf(Amenity.class) : EnumSet.copyOf(amenities));
        noiseLevel = Objects.requireNonNull(noiseLevel, "noiseLevel");
        conditionNote = Objects.requireNonNullElse(conditionNote, "").strip()
                .replace('\n', ' ').replace('\r', ' ');
    }

    public boolean matches(Set<Amenity> required, NoiseLevel noise) {
        return amenities.containsAll(required)
                && (noise == null || noiseLevel == noise);
    }

    public String amenitiesText() {
        return amenities.isEmpty() ? "None listed"
                : amenities.stream().map(Amenity::toString).collect(Collectors.joining(", "));
    }

    public String conditionText() {
        return conditionNote.isEmpty() ? "Not specified" : conditionNote;
    }
}
