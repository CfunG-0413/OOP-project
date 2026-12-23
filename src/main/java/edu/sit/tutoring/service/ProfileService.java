package edu.sit.tutoring.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import edu.sit.tutoring.data.DataManager;
import edu.sit.tutoring.model.PeerMentor;
import edu.sit.tutoring.model.Student;
import edu.sit.tutoring.model.Subject;
import edu.sit.tutoring.model.User;
import edu.sit.tutoring.util.InputValidator;

/** What a user may change on their own profile. */
public final class ProfileService {

    private final DataManager manager;

    public ProfileService() {
        this(DataManager.getInstance());
    }

    public ProfileService(DataManager manager) {
        this.manager = Objects.requireNonNull(manager, "manager");
    }

    public User getProfile(User user) {
        Objects.requireNonNull(user, "user");
        for (User stored : manager.getData().getUsers()) {
            if (stored.getId().equals(user.getId())) {
                return stored;
            }
        }
        throw new IllegalStateException("That account is no longer in the store.");
    }

    public void updateContact(User user, String fullName, String email) {
        String name = InputValidator.requireText(fullName, InputValidator.NAME_REQUIRED);
        String address = InputValidator.requireEmail(email);
        getProfile(user).updateContact(name, address);
        manager.saveUsers();
    }

    public List<Subject> listSubjects() {
        List<Subject> catalogue = new ArrayList<>(manager.getData().getSubjects());
        catalogue.sort((left, right) -> left.getCode().compareTo(right.getCode()));
        return List.copyOf(catalogue);
    }

    public void addTeachSubject(Student student, String subjectCode) {
        Objects.requireNonNull(student, "student");
        String code = requireCatalogued(subjectCode);
        if (student.getTeachSubjects().contains(code)) {
            throw new IllegalArgumentException(
                    "You already listed " + code + " as a subject you teach.");
        }
        student.addTeachSubject(code);
        manager.saveUsers();
    }

    public void removeTeachSubject(Student student, String subjectCode) {
        Objects.requireNonNull(student, "student");
        String code = requireOwned(student.getTeachSubjects(), subjectCode, "teach");
        student.removeTeachSubject(code);
        manager.saveUsers();
    }

    public void addLearnSubject(Student student, String subjectCode) {
        Objects.requireNonNull(student, "student");
        String code = requireCatalogued(subjectCode);
        if (student.getLearnSubjects().contains(code)) {
            throw new IllegalArgumentException("You already asked for help with " + code + ".");
        }
        student.addLearnSubject(code);
        manager.saveUsers();
    }

    public void removeLearnSubject(Student student, String subjectCode) {
        Objects.requireNonNull(student, "student");
        String code = requireOwned(student.getLearnSubjects(), subjectCode, "learn");
        student.removeLearnSubject(code);
        manager.saveUsers();
    }

    public void addMentorSubject(PeerMentor mentor, String subjectCode) {
        Objects.requireNonNull(mentor, "mentor");
        String code = requireCatalogued(subjectCode);
        if (mentor.getMentorSubjects().contains(code)) {
            throw new IllegalArgumentException("You already mentor " + code + ".");
        }
        mentor.addMentorSubject(code);
        manager.saveUsers();
    }

    public void removeMentorSubject(PeerMentor mentor, String subjectCode) {
        Objects.requireNonNull(mentor, "mentor");
        String code = requireOwned(mentor.getMentorSubjects(), subjectCode, "mentor");
        mentor.removeMentorSubject(code);
        manager.saveUsers();
    }

    private String requireCatalogued(String subjectCode) {
        String requested = InputValidator.requireText(subjectCode, "Choose a subject first.");
        for (Subject subject : manager.getData().getSubjects()) {
            if (subject.getCode().equalsIgnoreCase(requested)) {
                return subject.getCode();
            }
        }
        throw new IllegalArgumentException(
                "That subject is not in the catalogue yet. Ask an administrator to add it.");
    }

    private static String requireOwned(Iterable<String> owned, String subjectCode, String list) {
        String requested = InputValidator.requireText(subjectCode, "Choose a subject first.");
        for (String code : owned) {
            if (code.equalsIgnoreCase(requested)) {
                return code;
            }
        }
        throw new IllegalArgumentException(
                "That subject is not in your " + list + " list any more.");
    }
}
