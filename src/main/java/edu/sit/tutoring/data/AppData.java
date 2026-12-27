package edu.sit.tutoring.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import edu.sit.tutoring.model.Reservation;
import edu.sit.tutoring.model.StudySpace;
import edu.sit.tutoring.model.Subject;
import edu.sit.tutoring.model.TutoringRequest;
import edu.sit.tutoring.model.User;

/** All data kept in memory: entity lists, username index and id counters. */
public final class AppData {

    private final List<User> users = new ArrayList<>();
    private final List<Subject> subjects = new ArrayList<>();
    private final List<StudySpace> spaces = new ArrayList<>();
    private final List<TutoringRequest> requests = new ArrayList<>();
    private final List<Reservation> reservations = new ArrayList<>();
    private final Map<String, User> usersByUsername = new HashMap<>();
    private final Map<String, Integer> counters = new HashMap<>();

    public List<User> getUsers() {
        return Collections.unmodifiableList(users);
    }

    public List<Subject> getSubjects() {
        return Collections.unmodifiableList(subjects);
    }

    public List<StudySpace> getSpaces() {
        return Collections.unmodifiableList(spaces);
    }

    public List<TutoringRequest> getRequests() {
        return Collections.unmodifiableList(requests);
    }

    public List<Reservation> getReservations() {
        return Collections.unmodifiableList(reservations);
    }

    public void addUser(User user) {
        User stored = Objects.requireNonNull(user, "user");
        users.add(stored);
        usersByUsername.put(normalise(stored.getUsername()), stored);
    }

    public boolean removeUser(User user) {
        if (!users.remove(user)) {
            return false;
        }
        usersByUsername.remove(normalise(user.getUsername()));
        return true;
    }

    public User findByUsername(String username) {
        if (username == null) {
            return null;
        }
        return usersByUsername.get(normalise(username));
    }

    public void clear() {
        users.clear();
        subjects.clear();
        spaces.clear();
        requests.clear();
        reservations.clear();
        usersByUsername.clear();
        counters.clear();
    }

    public void addSubject(Subject subject) {
        subjects.add(Objects.requireNonNull(subject, "subject"));
    }

    public void replaceSubject(Subject existing, Subject replacement) {
        int index = subjects.indexOf(existing);
        if (index < 0) {
            throw new IllegalArgumentException("That subject is no longer in the catalogue.");
        }
        subjects.set(index, Objects.requireNonNull(replacement, "replacement"));
    }

    public void addSpace(StudySpace space) {
        spaces.add(Objects.requireNonNull(space, "space"));
    }

    public boolean removeSpace(StudySpace space) {
        return spaces.remove(space);
    }

    public void addRequest(TutoringRequest request) {
        requests.add(Objects.requireNonNull(request, "request"));
    }

    public void addReservation(Reservation reservation) {
        reservations.add(Objects.requireNonNull(reservation, "reservation"));
    }

    public void rebuildUsernameIndex() {
        usersByUsername.clear();
        for (User user : users) {
            usersByUsername.put(normalise(user.getUsername()), user);
        }
    }

    /** Returns the next id for a prefix, for example nextId("SL") gives SL-0001. */
    public String nextId(String prefix) {
        String key = requirePrefix(prefix);
        int next = currentCount(key) + 1;
        counters.put(key, next);
        if ("SP".equals(key)) {
            return String.format("%s-%03d", key, next);
        }
        return String.format("%s-%04d", key, next);
    }

    public void observeId(String prefix, int usedNumber) {
        String key = requirePrefix(prefix);
        if (usedNumber > currentCount(key)) {
            counters.put(key, usedNumber);
        }
    }

    private int currentCount(String key) {
        Integer current = counters.get(key);
        return current == null ? 0 : current;
    }

    private static String requirePrefix(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            throw new IllegalArgumentException("prefix must not be blank");
        }
        return prefix.trim().toUpperCase();
    }

    private static String normalise(String username) {
        return username.trim().toLowerCase();
    }
}
