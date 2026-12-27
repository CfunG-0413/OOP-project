package edu.sit.tutoring.ui.controller;

import java.util.Arrays;

import edu.sit.tutoring.model.User;
import edu.sit.tutoring.model.enums.UserRole;
import edu.sit.tutoring.service.AuthService;
import edu.sit.tutoring.ui.SceneNavigator;
import edu.sit.tutoring.util.InputValidator;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/**
 * Register screen.
 */
public final class RegisterController {

    private final SceneNavigator navigator;
    private final AuthService authService;

    @FXML private TextField fullNameField;
    @FXML private TextField emailField;
    @FXML private TextField usernameField;
    @FXML private TextField programField;
    @FXML private TextField yearField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private ComboBox<UserRole> roleBox;
    @FXML private VBox studentFields;
    @FXML private VBox mentorFields;
    @FXML private Label errorLabel;

    public RegisterController(SceneNavigator navigator) {
        this.navigator = navigator;
        this.authService = new AuthService();
    }

    @FXML
    private void initialize() {
        roleBox.getItems().setAll(UserRole.STUDENT, UserRole.PEER_MENTOR);
        roleBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(UserRole role) {
                return role == null ? "" : label(role);
            }

            @Override
            public UserRole fromString(String text) {
                return null;
            }
        });
        roleBox.getSelectionModel().select(UserRole.STUDENT);
        applyRole();
    }

    @FXML
    private void onRoleChanged() {
        applyRole();
    }

    @FXML
    private void onCreateAccount() {
        UserRole role = roleBox.getValue() == null ? UserRole.STUDENT : roleBox.getValue();

        char[] password = passwordField.getText().toCharArray();
        char[] confirmation = confirmPasswordField.getText().toCharArray();
        try {
            InputValidator.Form form = InputValidator.form()
                    .text(fullNameField.getText(), InputValidator.NAME_REQUIRED)
                    .email(emailField.getText())
                    .username(usernameField.getText())
                    .password(password, confirmation);

            if (role == UserRole.STUDENT) {
                form.text(programField.getText(), InputValidator.PROGRAM_REQUIRED)
                        .year(yearField.getText());
            }

            if (!form.isValid()) {
                showError(form.summary());
                return;
            }

            int yearOfStudy = role == UserRole.STUDENT
                    ? InputValidator.yearOfStudy(yearField.getText())
                    : 0;

            User user = authService.register(
                    fullNameField.getText(),
                    usernameField.getText(),
                    emailField.getText(),
                    password,
                    role,
                    role == UserRole.STUDENT ? programField.getText() : "",
                    yearOfStudy);

            clearForm();
            navigator.getSession().start(user);
            navigator.goToDashboard(user.getRole());
        } catch (IllegalArgumentException rejected) {
            showError(rejected.getMessage());
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
        }
    }

    @FXML
    private void onBackToSignIn() {
        navigator.goTo(SceneNavigator.LOGIN, SceneNavigator.APP_TITLE);
    }

    private void applyRole() {
        boolean mentor = UserRole.PEER_MENTOR.equals(roleBox.getValue());
        studentFields.setVisible(!mentor);
        studentFields.setManaged(!mentor);
        mentorFields.setVisible(mentor);
        mentorFields.setManaged(mentor);
    }

    private void clearForm() {
        passwordField.clear();
        confirmPasswordField.clear();
        clearError();
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void clearError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
    }

    private static String label(UserRole role) {
        switch (role) {
            case STUDENT:
                return "Student";
            case PEER_MENTOR:
                return "Peer mentor";
            case ADMINISTRATOR:
                return "Administrator";
            default:
                return role.name();
        }
    }
}
