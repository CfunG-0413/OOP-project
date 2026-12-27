package edu.sit.tutoring.ui.component;

import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.util.Duration;

/**
 * Banner with a message.
 * Success messages hide after three seconds. Errors stay until dismissed.
 */
public final class NotificationComponent extends HBox {

    private static final Duration SUCCESS_VISIBLE_FOR = Duration.seconds(3);

    private final Label messageLabel = new Label();
    private final Button dismissButton = new Button("Dismiss");
    private final PauseTransition autoHide = new PauseTransition(SUCCESS_VISIBLE_FOR);

    public NotificationComponent() {
        getStyleClass().add("notification");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(8);

        messageLabel.getStyleClass().add("notification-message");
        messageLabel.setWrapText(true);
        HBox.setHgrow(messageLabel, Priority.ALWAYS);

        dismissButton.getStyleClass().add("notification-dismiss");
        dismissButton.setOnAction(event -> dismiss());

        autoHide.setOnFinished(event -> dismiss());

        getChildren().addAll(messageLabel, dismissButton);
        hideBanner();
    }

    public void showSuccess(String message) {
        show(message, true);
    }

    public void showError(String message) {
        show(message, false);
    }

    public boolean isShowingMessage() {
        return isVisible();
    }

    public void dismiss() {
        autoHide.stop();
        messageLabel.setText("");
        getStyleClass().removeAll("notification-success", "notification-error");
        hideBanner();
    }

    private void show(String message, boolean success) {
        autoHide.stop();
        messageLabel.setText(message == null ? "" : message);
        getStyleClass().removeAll("notification-success", "notification-error");
        getStyleClass().add(success ? "notification-success" : "notification-error");
        setVisible(true);
        setManaged(true);
        if (success) {
            autoHide.playFromStart();
        }
    }

    private void hideBanner() {
        setVisible(false);
        setManaged(false);
    }
}
