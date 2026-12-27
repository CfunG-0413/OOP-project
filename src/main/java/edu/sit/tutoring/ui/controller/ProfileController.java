package edu.sit.tutoring.ui.controller;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import edu.sit.tutoring.model.Administrator;
import edu.sit.tutoring.model.PeerMentor;
import edu.sit.tutoring.model.Student;
import edu.sit.tutoring.model.Subject;
import edu.sit.tutoring.model.User;
import edu.sit.tutoring.service.MentorService;
import edu.sit.tutoring.service.ProfileService;
import edu.sit.tutoring.ui.SceneNavigator;
import edu.sit.tutoring.ui.component.AvailabilityEditor;
import edu.sit.tutoring.ui.component.NotificationComponent;
import edu.sit.tutoring.ui.component.Sidebar;
import edu.sit.tutoring.ui.component.SubjectPicker;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

/**
 * Profile screen.
 */
public final class ProfileController {

    private final SceneNavigator navigator;
    private final ProfileService profileService = new ProfileService();
    private final MentorService mentorService = new MentorService();

    @FXML private Sidebar sidebar;
    @FXML private NotificationComponent notification;
    @FXML private Label identityLabel;
    @FXML private TextField fullNameField;
    @FXML private TextField emailField;
    @FXML private VBox studentPanel;
    @FXML private VBox mentorPanel;
    @FXML private SubjectPicker teachPicker;
    @FXML private SubjectPicker learnPicker;
    @FXML private SubjectPicker mentorSubjectPicker;
    @FXML private AvailabilityEditor availabilityEditor;

    public ProfileController(SceneNavigator navigator) {
        this.navigator = navigator;
    }

    @FXML
    private void initialize() {
        User user = navigator.getSession().requireUser();
        sidebar.bind(navigator, user.getRole(), SceneNavigator.PROFILE);

        fullNameField.setText(user.getFullName());
        emailField.setText(user.getEmail());
        showIdentity(user);

        List<String> catalogue = new ArrayList<>();
        for (Subject subject : profileService.listSubjects()) {
            catalogue.add(subject.getCode());
        }

        boolean student = user instanceof Student;
        boolean mentor = user instanceof PeerMentor;
        show(studentPanel, student);
        show(mentorPanel, mentor);

        if (user instanceof Student) {
            bindStudentPickers((Student) user, catalogue);
        } else if (user instanceof PeerMentor) {
            bindMentorPanel((PeerMentor) user, catalogue);
        }
    }

    @FXML
    private void onSaveContact() {
        User user = navigator.getSession().requireUser();
        try {
            profileService.updateContact(user, fullNameField.getText(), emailField.getText());
            showIdentity(user);
            notification.showSuccess("Your details are saved.");
        } catch (RuntimeException failure) {
            notification.showError(failure.getMessage());
        }
    }

    private void bindStudentPickers(Student student, List<String> catalogue) {
        teachPicker.configure("Subjects I can teach", catalogue,
                code -> change(() -> profileService.addTeachSubject(student, code),
                        () -> showTeachSubjects(student),
                        "Added to the subjects you can teach."),
                code -> change(() -> profileService.removeTeachSubject(student, code),
                        () -> showTeachSubjects(student),
                        "Removed from the subjects you can teach."));
        learnPicker.configure("Subjects I need help with", catalogue,
                code -> change(() -> profileService.addLearnSubject(student, code),
                        () -> showLearnSubjects(student),
                        "Added to the subjects you need help with."),
                code -> change(() -> profileService.removeLearnSubject(student, code),
                        () -> showLearnSubjects(student),
                        "Removed from the subjects you need help with."));

        showTeachSubjects(student);
        showLearnSubjects(student);
    }

    private void bindMentorPanel(PeerMentor mentor, List<String> catalogue) {
        mentorSubjectPicker.configure("Subjects I mentor", catalogue,
                code -> change(() -> profileService.addMentorSubject(mentor, code),
                        () -> showMentorSubjects(mentor),
                        "Subject added."),
                code -> change(() -> profileService.removeMentorSubject(mentor, code),
                        () -> showMentorSubjects(mentor),
                        "Subject removed."));
        showMentorSubjects(mentor);

        availabilityEditor.setOnAddRequested((DayOfWeek day, LocalTime start, LocalTime end) -> {
            mentorService.addSlot(mentor, day, start, end);
            availabilityEditor.setSlots(mentorService.listSlots(mentor));
            showIdentity(mentor);
            notification.showSuccess("Window added.");
        });
        availabilityEditor.setOnRemoveRequested(slot -> {
            if (mentorService.removeSlot(mentor, slot)) {
                availabilityEditor.setSlots(mentorService.listSlots(mentor));
                notification.showSuccess("Window removed.");
            } else {
                availabilityEditor.showError("That window is no longer in your availability.");
            }
        });
        availabilityEditor.setSlots(mentorService.listSlots(mentor));
    }

    private void change(Runnable mutation, Runnable refresh, String successMessage) {
        try {
            mutation.run();
            refresh.run();
            notification.showSuccess(successMessage);
        } catch (RuntimeException refusal) {
            notification.showError(refusal.getMessage());
        }
    }

    private void showTeachSubjects(Student student) {
        teachPicker.refresh(student.getTeachSubjects());
    }

    private void showLearnSubjects(Student student) {
        learnPicker.refresh(student.getLearnSubjects());
    }

    private void showMentorSubjects(PeerMentor mentor) {
        mentorSubjectPicker.refresh(mentor.getMentorSubjects());
    }

    private void showIdentity(User user) {
        StringBuilder text = new StringBuilder()
                .append(user.getFullName()).append(" · ").append(user.roleLabel()).append('\n')
                .append("Username: ").append(user.getUsername()).append('\n')
                .append("Account: ").append(user.getId()).append('\n')
                .append("Member since: ").append(user.getCreatedAt());

        if (user instanceof Student) {
            Student student = (Student) user;
            text.append('\n').append("Programme: ").append(student.getProgram())
                    .append(" · Year ").append(student.getYearOfStudy());
        } else if (user instanceof PeerMentor) {
            PeerMentor mentor = (PeerMentor) user;
            text.append('\n').append("Mentoring: ").append(mentor.getMentorSubjects().isEmpty()
                    ? "no subjects yet" : String.join(", ", mentor.getMentorSubjects()));
        } else if (user instanceof Administrator) {
            Administrator administrator = (Administrator) user;
            text.append('\n').append("Title: ").append(administrator.getStaffTitle().isBlank()
                    ? "Administrator" : administrator.getStaffTitle());
        }

        identityLabel.setText(text.toString());
    }

    private static void show(VBox panel, boolean visible) {
        panel.setVisible(visible);
        panel.setManaged(visible);
    }
}
