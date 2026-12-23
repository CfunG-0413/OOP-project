package edu.sit.tutoring.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import edu.sit.tutoring.data.DataManager;
import edu.sit.tutoring.model.PeerMentor;
import edu.sit.tutoring.model.Reservation;
import edu.sit.tutoring.model.Student;
import edu.sit.tutoring.model.StudySpace;
import edu.sit.tutoring.model.TutoringRequest;
import edu.sit.tutoring.model.User;
import edu.sit.tutoring.model.enums.RequestStatus;

/** Builds the number cards shown on each dashboard. */
public final class DashboardService {

    /** One card: a value, a label and a short hint. */
    public static final class Card {

        private final String value;
        private final String label;
        private final String hint;

        public Card(String value, String label, String hint) {
            this.value = value;
            this.label = label;
            this.hint = hint;
        }

        public String value() {
            return value;
        }

        public String label() {
            return label;
        }

        public String hint() {
            return hint;
        }
    }

    private final DataManager manager;
    private final Clock clock;

    public DashboardService() {
        this(DataManager.getInstance(), Clock.systemDefaultZone());
    }

    public DashboardService(DataManager manager) {
        this(manager, Clock.systemDefaultZone());
    }

    public DashboardService(DataManager manager, Clock clock) {
        this.manager = Objects.requireNonNull(manager, "manager");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public List<Card> cardsFor(User user) {
        Objects.requireNonNull(user, "user");
        switch (user.getRole()) {
            case STUDENT:
                return studentCards(user);
            case PEER_MENTOR:
                return mentorCards(user);
            case ADMINISTRATOR:
                return adminCards();
            default:
                throw new IllegalArgumentException("Unknown role " + user.getRole());
        }
    }

    private List<Card> studentCards(User user) {
        int openSent = 0;
        int partnerships = 0;
        for (TutoringRequest request : manager.getData().getRequests()) {
            boolean mine = request.getStudentId().equals(user.getId());
            boolean theirs = request.getTargetId().equals(user.getId());
            if (!mine && !theirs) {
                continue;
            }
            if (mine && request.getStatus() == RequestStatus.PENDING) {
                openSent++;
            }
            if (request.getStatus() == RequestStatus.ACCEPTED) {
                partnerships++;
            }
        }

        int upcoming = 0;
        LocalDate today = LocalDate.now(clock);
        for (Reservation reservation : manager.getData().getReservations()) {
            if (reservation.isActive() && reservation.getReservedById().equals(user.getId())
                    && !reservation.getDate().isBefore(today)) {
                upcoming++;
            }
        }

        int learning = 0;
        if (user instanceof Student) {
            learning = ((Student) user).getLearnSubjects().size();
        }

        List<Card> cards = new ArrayList<>();
        cards.add(card(openSent, "Requests waiting", "Sent and not answered yet"));
        cards.add(card(partnerships, "Partnerships", "Requests accepted, either direction"));
        cards.add(card(upcoming, "Upcoming bookings", "Active reservations from today"));
        cards.add(card(learning, "Subjects I need help with", "Chosen on your profile"));
        return List.copyOf(cards);
    }

    private List<Card> mentorCards(User user) {
        int waiting = 0;
        int accepted = 0;
        for (TutoringRequest request : manager.getData().getRequests()) {
            if (!request.getTargetId().equals(user.getId())) {
                continue;
            }
            if (request.getStatus() == RequestStatus.PENDING) {
                waiting++;
            }
            if (request.getStatus() == RequestStatus.ACCEPTED) {
                accepted++;
            }
        }

        int upcoming = 0;
        LocalDate today = LocalDate.now(clock);
        for (Reservation reservation : manager.getData().getReservations()) {
            if (reservation.isActive() && !reservation.getDate().isBefore(today)) {
                for (TutoringRequest request : manager.getData().getRequests()) {
                    if (request.getId().equals(reservation.getRequestId())
                            && (request.getTargetId().equals(user.getId())
                            || request.getStudentId().equals(user.getId()))) {
                        upcoming++;
                        break;
                    }
                }
            }
        }

        PeerMentor mentor = user instanceof PeerMentor ? (PeerMentor) user : null;
        int subjects = mentor == null ? 0 : mentor.getMentorSubjects().size();
        int windows = mentor == null ? 0 : mentor.getAvailability().size();

        List<Card> cards = new ArrayList<>();
        cards.add(card(waiting, "Requests to answer", "Sent to you and still pending"));
        cards.add(card(accepted, "Sessions agreed", "Requests you accepted"));
        cards.add(card(upcoming, "Upcoming sessions", "Booked sessions from today"));
        cards.add(card(subjects, "Subjects I mentor", "Add more on your profile"));
        cards.add(card(windows, "Availability windows", "When students can book you"));
        return List.copyOf(cards);
    }

    private List<Card> adminCards() {
        int activeUsers = 0;
        for (User user : manager.getData().getUsers()) {
            if (user.isActive()) {
                activeUsers++;
            }
        }

        int activeSpaces = 0;
        int windows = 0;
        for (StudySpace space : manager.getData().getSpaces()) {
            if (space.isActive()) {
                activeSpaces++;
                windows += space.getSlots().size();
            }
        }

        int activeBookings = 0;
        for (Reservation reservation : manager.getData().getReservations()) {
            if (reservation.isActive()) {
                activeBookings++;
            }
        }

        List<Card> cards = new ArrayList<>();
        cards.add(card(manager.getData().getUsers().size(), "Accounts", activeUsers + " active"));
        cards.add(card(manager.getData().getSubjects().size(), "Subjects",
                "The catalogue every picker reads"));
        cards.add(card(activeSpaces, "Spaces open", windows + " bookable windows"));
        cards.add(card(activeBookings, "Active bookings", "Across every space"));
        return List.copyOf(cards);
    }

    private static Card card(int count, String label, String hint) {
        return new Card(count == 0 ? "None yet" : Integer.toString(count), label, hint);
    }
}
