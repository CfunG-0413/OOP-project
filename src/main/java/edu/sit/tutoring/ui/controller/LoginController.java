package edu.sit.tutoring.ui.controller;

import java.util.Arrays;

import edu.sit.tutoring.model.User;
import edu.sit.tutoring.service.AuthService;
import edu.sit.tutoring.ui.SceneNavigator;
import edu.sit.tutoring.util.InputValidator;
import edu.sit.tutoring.util.InvalidLoginException;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Login screen.
 */
public final class LoginController {

    private final SceneNavigator navigator;
    private final AuthService authService;

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    public LoginController(SceneNavigator navigator) {
        this.navigator = navigator;
        this.authService = new AuthService();
    }

    @FXML
    private void initialize() {
        int skipped = navigator.getSession().takeSkippedRows();
        if (skipped > 0) {
            showError(skipped + (skipped == 1 ? " row" : " rows")
                    + " in data/ could not be read and were skipped. The previous file is"
                    + " kept as a .bak copy.");
        }
    }

    @FXML
    private void onSignIn() {
        if (InputValidator.textProblem(usernameField.getText(),
                InputValidator.CREDENTIALS_REQUIRED) != null
                || passwordField.getText().isEmpty()) {
            showError(InputValidator.CREDENTIALS_REQUIRED);
            passwordField.requestFocus();
            return;
        }

        char[] password = passwordField.getText().toCharArray();
        try {
            User user = authService.login(usernameField.getText(), password);
            clearError();
            passwordField.clear();
            navigator.getSession().start(user);
            navigator.goToDashboard(user.getRole());
        } catch (InvalidLoginException failure) {
            passwordField.clear();
            passwordField.requestFocus();
            showError(failure.getMessage());
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    @FXML
    private void onCreateAccount() {
        navigator.goTo(SceneNavigator.REGISTER, "Create account");
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
    }

    private void clearError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
    }
}
