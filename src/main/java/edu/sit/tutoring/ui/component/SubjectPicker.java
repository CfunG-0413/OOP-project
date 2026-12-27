package edu.sit.tutoring.ui.component;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Lets the user add or remove a subject from a list.
 */
public final class SubjectPicker extends VBox {

    private final Label titleLabel = new Label();
    private final ComboBox<String> catalogueBox = new ComboBox<>();
    private final ListView<String> selectedList = new ListView<>();
    private final Label errorLabel = new Label();

    private Consumer<String> addHandler = code -> { };
    private Consumer<String> removeHandler = code -> { };

    public SubjectPicker() {
        getStyleClass().add("subject-picker");
        setSpacing(6);
        build();
    }

    public void configure(String title, List<String> catalogue,
                          Consumer<String> onAdd, Consumer<String> onRemove) {
        titleLabel.setText(title);
        catalogueBox.getItems().setAll(catalogue);
        addHandler = Objects.requireNonNull(onAdd, "onAdd");
        removeHandler = Objects.requireNonNull(onRemove, "onRemove");
    }

    public void refresh(Collection<String> selected) {
        selectedList.getItems().setAll(selected);
    }

    public void showError(String message) {
        errorLabel.setText(message == null ? "" : message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    public void clearError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    private void build() {
        titleLabel.getStyleClass().add("section-title");
        titleLabel.setWrapText(true);

        catalogueBox.setMaxWidth(Double.MAX_VALUE);
        catalogueBox.setPromptText("Subject code");
        HBox.setHgrow(catalogueBox, Priority.ALWAYS);

        Button addButton = new Button("Add");
        addButton.getStyleClass().add("button-secondary");
        addButton.setOnAction(event -> requestAdd());

        HBox row = new HBox(8, catalogueBox, addButton);
        row.setAlignment(Pos.CENTER_LEFT);

        selectedList.getStyleClass().add("slot-list");
        selectedList.setPrefHeight(96);

        Button removeButton = new Button("Remove selected");
        removeButton.getStyleClass().add("button-secondary");
        removeButton.setOnAction(event -> requestRemove());

        errorLabel.getStyleClass().add("error-label");
        errorLabel.setWrapText(true);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        getChildren().addAll(titleLabel, row, errorLabel, selectedList, removeButton);
    }

    private void requestAdd() {
        String code = catalogueBox.getValue();
        if (code == null || code.isBlank()) {
            showError("Choose a subject code first.");
            return;
        }
        try {
            clearError();
            addHandler.accept(code);
        } catch (IllegalArgumentException | IllegalStateException refusal) {
            showError(refusal.getMessage());
        }
    }

    private void requestRemove() {
        String code = selectedList.getSelectionModel().getSelectedItem();
        if (code == null) {
            showError("Select a subject in the list before removing it.");
            return;
        }
        try {
            clearError();
            removeHandler.accept(code);
            selectedList.getSelectionModel().clearSelection();
        } catch (IllegalArgumentException | IllegalStateException refusal) {
            showError(refusal.getMessage());
        }
    }
}
