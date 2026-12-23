package edu.sit.tutoring.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import edu.sit.tutoring.data.DataManager;
import edu.sit.tutoring.model.Subject;
import edu.sit.tutoring.model.User;
import edu.sit.tutoring.model.enums.UserRole;
import edu.sit.tutoring.util.InputValidator;

/** Administrator actions: list users, switch accounts on or off, and edit subjects. */
public final class AdminService {

    private static final int MAX_SUBJECT_CODE_LENGTH = 10;

    private final DataManager manager;

    public AdminService() {
        this(DataManager.getInstance());
    }

    public AdminService(DataManager manager) {
        this.manager = Objects.requireNonNull(manager, "manager");
    }

    /** All accounts, sorted by role and then username. */
    public List<User> listUsers() {
        List<User> users = new ArrayList<>(manager.getData().getUsers());
        users.sort((left, right) -> {
            int byRole = Integer.compare(left.getRole().ordinal(), right.getRole().ordinal());
            if (byRole != 0) {
                return byRole;
            }
            return left.getUsername().compareTo(right.getUsername());
        });
        return List.copyOf(users);
    }

    /** Switches an account on or off. The last active admin cannot be switched off. */
    public User setActive(User user, boolean active) {
        Objects.requireNonNull(user, "user");
        User stored = requireStored(user);

        if (!active && stored.getRole() == UserRole.ADMINISTRATOR && stored.isActive()
                && activeAdministrators() <= 1) {
            throw new IllegalArgumentException(
                    "This is the last active administrator. Create another one before "
                            + "deactivating this account.");
        }

        stored.setActive(active);
        manager.saveUsers();
        return stored;
    }

    public List<Subject> listSubjects() {
        List<Subject> catalogue = new ArrayList<>(manager.getData().getSubjects());
        catalogue.sort((left, right) -> left.getCode().compareTo(right.getCode()));
        return List.copyOf(catalogue);
    }

    public Subject addSubject(String code, String name) {
        String subjectCode = requireNewCode(code);
        String subjectName = InputValidator.requireText(name, "Enter the subject name.");

        Subject subject = new Subject(subjectCode, subjectName);
        manager.getData().addSubject(subject);
        manager.saveSubjects();
        return subject;
    }

    public Subject renameSubject(String code, String newName) {
        String subjectName = InputValidator.requireText(newName, "Enter the subject name.");
        Subject existing = findByCode(code);
        if (existing == null) {
            throw new IllegalArgumentException("No subject with that code is in the catalogue.");
        }

        Subject renamed = new Subject(existing.getCode(), subjectName);
        manager.getData().replaceSubject(existing, renamed);
        manager.saveSubjects();
        return renamed;
    }

    private User requireStored(User user) {
        for (User stored : manager.getData().getUsers()) {
            if (stored.getId().equals(user.getId())) {
                return stored;
            }
        }
        throw new IllegalArgumentException("That account is no longer in the list.");
    }

    private int activeAdministrators() {
        int count = 0;
        for (User user : manager.getData().getUsers()) {
            if (user.getRole() == UserRole.ADMINISTRATOR && user.isActive()) {
                count++;
            }
        }
        return count;
    }

    private Subject findByCode(String code) {
        if (code == null) {
            return null;
        }
        String wanted = code.trim();
        for (Subject subject : manager.getData().getSubjects()) {
            if (subject.getCode().equalsIgnoreCase(wanted)) {
                return subject;
            }
        }
        return null;
    }

    private String requireNewCode(String code) {
        String subjectCode = InputValidator.requireText(code, "Enter a subject code, e.g. CS102.");
        if (InputValidator.hasWhitespace(subjectCode)
                || subjectCode.length() > MAX_SUBJECT_CODE_LENGTH) {
            throw new IllegalArgumentException("A subject code is one short word, e.g. CS102.");
        }
        if (findByCode(subjectCode) != null) {
            throw new IllegalArgumentException("That subject code is already in the catalogue.");
        }
        return subjectCode.toUpperCase();
    }
}
