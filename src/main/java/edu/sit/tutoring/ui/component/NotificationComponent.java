package edu.sit.tutoring.ui.component;

import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.util.Duration;

/**
 * The inline banner above a screen's content (blueprint 5): a success message takes itself
 * away after three seconds, an error stays until it is dismissed.
 *
 * <p>The asymmetry is the point. A success confirms something that already happened, so it
 * should not sit in the way; an error is the reason an action did not happen, and a message
 * that disappears while it is being read is worse than no message.
 *
 * <p>It is a component, not a dialog: no window opens, nothing must be clicked before the
 * screen is usable again, and one instance serves every screen that hosts it.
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
        // A second message replaces the first and restarts the clock, so a burst of actions
        // cannot leave an old confirmation on screen beside a new one.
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

    /** Hidden and unmanaged: an invisible banner must not leave a gap in the layout. */
    private void hideBanner() {
        setVisible(false);
        setManaged(false);
    }
}
