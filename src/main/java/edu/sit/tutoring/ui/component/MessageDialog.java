package edu.sit.tutoring.ui.component;

import java.util.Optional;

import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;

/**
 * Dialog for writing a short request message.
 */
public final class MessageDialog {

    private MessageDialog() {
    }

    public static String ask(String header, String content, int maxLength) {
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Send request");
        dialog.setHeaderText(header);

        TextArea area = new TextArea(content);
        area.setWrapText(true);
        area.setPrefRowCount(4);
        area.setPromptText("What do you need help with?");

        Label counter = new Label("0 / " + maxLength + " characters");
        counter.getStyleClass().add("hint-label");
        area.textProperty().addListener((observable, oldText, newText) -> {
            if (newText.length() > maxLength) {
                area.setText(oldText);
                return;
            }
            counter.setText(newText.length() + " / " + maxLength + " characters");
        });

        VBox box = new VBox(8, area, counter);
        box.setPadding(new Insets(8, 0, 0, 0));
        dialog.getDialogPane().setContent(box);

        ButtonType send = new ButtonType("Send", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(send, cancel);

        dialog.setResultConverter(button -> button == send ? area.getText() : null);
        Optional<String> result = dialog.showAndWait();
        return result.isPresent() ? result.get() : null;
    }
}
