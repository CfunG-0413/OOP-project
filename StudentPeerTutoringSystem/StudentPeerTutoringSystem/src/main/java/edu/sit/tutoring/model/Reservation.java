package edu.sit.tutoring.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

import edu.sit.tutoring.model.enums.ReservationStatus;

/** One booking of a study space for a date and time. */
public final class Reservation {

    private final String id;
    private final String requestId;
    private final String spaceId;
    private final String reservedById;
    private final LocalDate date;
    private final LocalTime start;
    private final LocalTime end;
    private final LocalDate createdAt;
    private ReservationStatus status;

    public Reservation(String id, String requestId, String spaceId, String reservedById,
                       LocalDate date, LocalTime start, LocalTime end,
                       ReservationStatus status, LocalDate createdAt) {
        this.id = ModelChecks.requireText(id, "id");
        this.requestId = ModelChecks.requireText(requestId, "requestId");
        this.spaceId = ModelChecks.requireText(spaceId, "spaceId");
        this.reservedById = ModelChecks.requireText(reservedById, "reservedById");
        this.date = Objects.requireNonNull(date, "date");
        this.start = Objects.requireNonNull(start, "start");
        this.end = Objects.requireNonNull(end, "end");
        this.status = Objects.requireNonNull(status, "status");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("start " + start + " must be before end " + end);
        }
    }

    public String getId() {
        return id;
    }

    public String getRequestId() {
        return requestId;
    }

    public String getSpaceId() {
        return spaceId;
    }

    public String getReservedById() {
        return reservedById;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getStart() {
        return start;
    }

    public LocalTime getEnd() {
        return end;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public LocalDate getCreatedAt() {
        return createdAt;
    }

    public boolean isActive() {
        return status == ReservationStatus.ACTIVE;
    }

    public void cancel() {
        this.status = ReservationStatus.CANCELLED;
    }

    /** True when this booking and another window are on the same date and share time. */
    public boolean clashesWith(LocalDate otherDate, LocalTime otherStart, LocalTime otherEnd) {
        Objects.requireNonNull(otherDate, "otherDate");
        Objects.requireNonNull(otherStart, "otherStart");
        Objects.requireNonNull(otherEnd, "otherEnd");
        return date.equals(otherDate)
                && start.isBefore(otherEnd)
                && end.isAfter(otherStart);
    }

    @Override
    public String toString() {
        return "Reservation{" + id + ", space " + spaceId + ", " + date
                + " " + start + "-" + end + ", " + status + "}";
    }
}
