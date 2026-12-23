package edu.sit.tutoring.service;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import edu.sit.tutoring.data.DataManager;
import edu.sit.tutoring.model.AvailabilitySlot;
import edu.sit.tutoring.model.PeerMentor;
import edu.sit.tutoring.model.Student;
import edu.sit.tutoring.model.Subject;
import edu.sit.tutoring.model.User;
import edu.sit.tutoring.util.InputValidator;
import edu.sit.tutoring.util.MatchResult;

/** Finds mentors or student partners for a subject. */
public final class MatchingService {

    private final DataManager manager;

    public MatchingService() {
        this(DataManager.getInstance());
    }

    public MatchingService(DataManager manager) {
        this.manager = Objects.requireNonNull(manager, "manager");
    }

    /** Active mentors who teach the subject and are free in the given window. */
    public List<MatchResult> findMatches(String subjectCode, DayOfWeek day,
                                         LocalTime start, LocalTime end) {
        String code = requireCatalogued(subjectCode);
        boolean windowed = day != null && start != null && end != null;

        List<MatchResult> matches = new ArrayList<>();
        for (User user : manager.getData().getUsers()) {
            if (!(user instanceof PeerMentor)) {
                continue;
            }
            PeerMentor mentor = (PeerMentor) user;
            if (!mentor.isActive()) {
                continue;
            }
            if (!teaches(mentor.getMentorSubjects(), code)) {
                continue;
            }

            int score = 3;
            String reason = "Teaches " + code;

            if (windowed) {
                AvailabilitySlot slot = coveringSlot(mentor.getAvailability(), day, start, end);
                if (slot == null) {
                    continue;
                }
                score += 2;
                if (!slot.getStart().isAfter(start)) {
                    score += 1;
                }
                reason = reason + " · " + MentorService.describe(slot)
                        + " covers " + hhmm(start) + "–" + hhmm(end);
            }

            matches.add(new MatchResult(mentor.getId(), mentor.getFullName(),
                    mentor.getRole(), score, reason));
        }

        return ranked(matches);
    }

    /** Active students who can teach the subject, excluding the caller. */
    public List<MatchResult> findPartnerMatches(User me, String subjectCode) {
        Objects.requireNonNull(me, "me");
        String code = requireCatalogued(subjectCode);

        List<MatchResult> matches = new ArrayList<>();
        for (User user : manager.getData().getUsers()) {
            if (!(user instanceof Student)) {
                continue;
            }
            Student student = (Student) user;
            if (student.getId().equals(me.getId()) || !student.isActive()) {
                continue;
            }
            if (!teaches(student.getTeachSubjects(), code)) {
                continue;
            }

            int shared = 0;
            if (me instanceof Student) {
                for (String subject : ((Student) me).getTeachSubjects()) {
                    if (student.getTeachSubjects().contains(subject)) {
                        shared++;
                    }
                }
            }

            int score = 3 + shared;
            String reason = "Can teach " + code
                    + (shared == 0 ? "" : " · " + shared + " subject"
                            + (shared == 1 ? "" : "s") + " in common");
            matches.add(new MatchResult(student.getId(), student.getFullName(),
                    student.getRole(), score, reason));
        }

        return ranked(matches);
    }

    /** Highest score first; equal scores use the smaller user id. */
    private static List<MatchResult> ranked(List<MatchResult> matches) {
        matches.sort((left, right) -> {
            if (left.score() != right.score()) {
                return right.score() - left.score();
            }
            return left.userId().compareTo(right.userId());
        });
        return List.copyOf(matches);
    }

    private static boolean teaches(Set<String> subjects, String code) {
        for (String subject : subjects) {
            if (subject.equalsIgnoreCase(code)) {
                return true;
            }
        }
        return false;
    }

    private static AvailabilitySlot coveringSlot(List<AvailabilitySlot> slots, DayOfWeek day,
                                                 LocalTime start, LocalTime end) {
        for (AvailabilitySlot slot : slots) {
            if (slot.getDay() == day && slot.covers(start, end)) {
                return slot;
            }
        }
        return null;
    }

    private String requireCatalogued(String subjectCode) {
        String requested = InputValidator.requireText(subjectCode, "Choose a subject first.");
        for (Subject subject : manager.getData().getSubjects()) {
            if (subject.getCode().equalsIgnoreCase(requested)) {
                return subject.getCode();
            }
        }
        throw new IllegalArgumentException("That subject is not in the catalogue yet.");
    }

    private static String hhmm(LocalTime time) {
        return String.format("%02d:%02d", time.getHour(), time.getMinute());
    }
}
