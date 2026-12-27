package edu.sit.tutoring.ui.component;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import edu.sit.tutoring.model.AvailabilitySlot;
import edu.sit.tutoring.service.MentorService;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Editor for weekly availability slots.
 */
public final class AvailabilityEditor extends VBox {

    @FunctionalInterface
    public interface SlotRequestHandler {
        void onAddRequested(DayOfWeek day, LocalTime start, LocalTime end);
    }

    private static final LocalTime FIRST_START = LocalTime.of(8, 0);
    private static final LocalTime LAST_END = LocalTime.of(20, 0);
    private static final int STEP_MINUTES = 30;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final ComboBox<DayOfWeek> dayBox = new ComboBox<>();
    private final ComboBox<LocalTime> startBox = new ComboBox<>();
    private final ComboBox<LocalTime> endBox = new ComboBox<>();
    private final ListView<AvailabilitySlot> slotList = new ListView<>();
    private final Label errorLabel = new Label();

    private SlotRequestHandler addHandler = (day, start, end) -> { };
    private Consumer<AvailabilitySlot> removeHandler = slot -> { };

    public AvailabilityEditor() {
        getStyleClass().add("availability-editor");
        setSpacing(8);
        build();
    }

    public void setOnAddRequested(SlotRequestHandler handler) {
        this.addHandler = Objects.requireNonNull(handler, "handler");
    }

    public void setOnRemoveRequested(Consumer<AvailabilitySlot> handler) {
        this.removeHandler = Objects.requireNonNull(handler, "handler");
    }

    public void setSlots(List<AvailabilitySlot> slots) {
        slotList.getItems().setAll(slots);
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

    public void clearInput() {
        dayBox.getSelectionModel().clearSelection();
        startBox.getSelectionModel().clearSelection();
        endBox.getSelectionModel().clearSelection();
    }

    private void build() {
        Label title = new Label("Weekly availability");
        title.getStyleClass().add("section-title");

        dayBox.setItems(FXCollections.observableArrayList(DayOfWeek.values()));
        dayBox.setPromptText("Day");
        startBox.setItems(FXCollections.observableArrayList(
                times(FIRST_START, LAST_END.minusMinutes(STEP_MINUTES))));
        startBox.setPromptText("From");
        endBox.setItems(FXCollections.observableArrayList(
                times(FIRST_START.plusMinutes(STEP_MINUTES), LAST_END)));
        endBox.setPromptText("To");

        Button addButton = new Button("Add window");
        addButton.getStyleClass().add("button-secondary");
        addButton.setOnAction(event -> requestAdd());

        HBox row = new HBox(8, dayBox, startBox, endBox, addButton);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(dayBox, Priority.ALWAYS);
        HBox.setHgrow(startBox, Priority.ALWAYS);
        HBox.setHgrow(endBox, Priority.ALWAYS);

        slotList.getStyleClass().add("slot-list");
        slotList.setPrefHeight(140);
        slotList.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(AvailabilitySlot slot, boolean empty) {
                super.updateItem(slot, empty);
                setText(empty || slot == null ? null : MentorService.describe(slot));
            }
        });

        Button removeButton = new Button("Remove selected");
        removeButton.getStyleClass().add("button-secondary");
        removeButton.setOnAction(event -> requestRemove());

        errorLabel.getStyleClass().add("error-label");
        errorLabel.setWrapText(true);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        getChildren().addAll(title, row, errorLabel, slotList, removeButton);
    }

    private void requestAdd() {
        DayOfWeek day = dayBox.getValue();
        LocalTime start = startBox.getValue();
        LocalTime end = endBox.getValue();

        if (day == null || start == null || end == null) {
            showError("Choose a day, a start time and an end time.");
            return;
        }
        if (!start.isBefore(end)) {
            showError("The end time must be after the start time.");
            return;
        }

        try {
            addHandler.onAddRequested(day, start, end);
            clearError();
            clearInput();
        } catch (IllegalArgumentException refusal) {
            showError(refusal.getMessage());
        }
    }

    private void requestRemove() {
        AvailabilitySlot selected = slotList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a window in the list before removing it.");
            return;
        }
        removeHandler.accept(selected);
        slotList.getSelectionModel().clearSelection();
    }

    private static List<LocalTime> times(LocalTime from, LocalTime to) {
        List<LocalTime> values = new ArrayList<>();
        for (LocalTime time = from; !time.isAfter(to); time = time.plusMinutes(STEP_MINUTES)) {
            values.add(time);
        }
        return values;
    }

    public static String formatTime(LocalTime time) {
        return time.format(TIME);
    }
}
