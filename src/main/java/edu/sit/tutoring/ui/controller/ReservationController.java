package edu.sit.tutoring.ui.controller;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.EnumSet;

import edu.sit.tutoring.model.Reservation;
import edu.sit.tutoring.model.StudySpace;
import edu.sit.tutoring.model.SpaceFeatures;
import edu.sit.tutoring.model.SpaceFeatures.Amenity;
import edu.sit.tutoring.model.SpaceFeatures.NoiseLevel;
import edu.sit.tutoring.model.TutoringRequest;
import edu.sit.tutoring.model.User;
import edu.sit.tutoring.model.enums.RequestStatus;
import edu.sit.tutoring.model.enums.SpaceType;
import edu.sit.tutoring.service.ReservationService;
import edu.sit.tutoring.service.StudySpaceService;
import edu.sit.tutoring.service.TutoringRequestService;
import edu.sit.tutoring.ui.SceneNavigator;
import edu.sit.tutoring.ui.component.NotificationComponent;
import edu.sit.tutoring.ui.component.Sidebar;
import edu.sit.tutoring.util.InputValidator;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;

/**
 * Reservation screen: find a free space and book it.
 */
public final class ReservationController {

    private final SceneNavigator navigator;
    private final ReservationService reservations = new ReservationService();
    private final StudySpaceService spaces = new StudySpaceService();
    private final TutoringRequestService requests = new TutoringRequestService();

    @FXML private Sidebar sidebar;
    @FXML private NotificationComponent notification;

    @FXML private DatePicker datePicker;
    @FXML private TextField startField;
    @FXML private TextField endField;
    @FXML private TableView<StudySpace> spacesTable;
    @FXML private TableColumn<StudySpace, String> spaceNameColumn;
    @FXML private TableColumn<StudySpace, String> spaceLocationColumn;
    @FXML private TableColumn<StudySpace, Number> spaceSeatsColumn;
    @FXML private TableColumn<StudySpace, String> spaceTypeColumn;
    @FXML private TableColumn<StudySpace, String> amenitiesColumn;
    @FXML private TableColumn<StudySpace, String> noiseColumn;
    @FXML private TableColumn<StudySpace, String> conditionColumn;
    @FXML private CheckBox whiteboardBox;
    @FXML private CheckBox projectorBox;
    @FXML private CheckBox outletsBox;
    @FXML private CheckBox wifiBox;
    @FXML private ComboBox<String> noiseBox;
    @FXML private Label selectedSpaceDetails;
    @FXML private ComboBox<RequestOption> requestBox;
    @FXML private Button bookButton;

    @FXML private TableView<BookingRow> bookingsTable;
    @FXML private TableColumn<BookingRow, String> bookingSpaceColumn;
    @FXML private TableColumn<BookingRow, String> bookingDateColumn;
    @FXML private TableColumn<BookingRow, String> bookingWindowColumn;
    @FXML private TableColumn<BookingRow, String> bookingRequestColumn;
    @FXML private TableColumn<BookingRow, String> bookingStatusColumn;
    @FXML private Button cancelButton;

    public static final class RequestOption {

        private final TutoringRequest request;
        private final String label;

        public RequestOption(TutoringRequest request, String label) {
            this.request = request;
            this.label = label;
        }

        public TutoringRequest request() {
            return request;
        }

        public String label() {
            return label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final class BookingRow {

        private final Reservation reservation;
        private final String spaceName;
        private final String requestLabel;

        private BookingRow(Reservation reservation, String spaceName, String requestLabel) {
            this.reservation = reservation;
            this.spaceName = spaceName;
            this.requestLabel = requestLabel;
        }

        private Reservation reservation() {
            return reservation;
        }

        private String spaceName() {
            return spaceName;
        }

        private String requestLabel() {
            return requestLabel;
        }
    }

    public ReservationController(SceneNavigator navigator) {
        this.navigator = navigator;
    }

    @FXML
    private void initialize() {
        User me = navigator.getSession().requireUser();
        sidebar.bind(navigator, me.getRole(), SceneNavigator.RESERVATIONS);

        datePicker.setValue(LocalDate.now());
        startField.setText("09:00");
        endField.setText("10:00");

        noiseBox.getItems().setAll("Any noise level", "Quiet", "Moderate", "Lively");
        noiseBox.getSelectionModel().selectFirst();
        spacesTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, selected) -> showSpaceDetails(selected));
        // Search again after changing any filter, so an old selection cannot be booked by accident.
        for (CheckBox box : List.of(whiteboardBox, projectorBox, outletsBox, wifiBox)) {
            box.selectedProperty().addListener((observable, previous, selected) -> spacesTable.getItems().clear());
        }
        noiseBox.valueProperty().addListener((observable, previous, selected) -> spacesTable.getItems().clear());
        bindSpaceColumns();
        bindBookingColumns();

        spacesTable.setPlaceholder(placeholder("Search a date and a window to see free spaces."));
        bookingsTable.setPlaceholder(placeholder("No bookings yet."));

        bookingsTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, row) -> cancelButton.setDisable(
                        row == null || !row.reservation().isActive()));
        cancelButton.setDisable(true);

        refreshRequests(me);
        refreshBookings(me);
    }

    @FXML
    private void onSearch() {
        try {
            LocalDate date = InputValidator.requireDate(datePicker.getValue());
            LocalTime start = InputValidator.requireTime(startField.getText());
            LocalTime end = InputValidator.requireTime(endField.getText());

            List<StudySpace> free = spaces.findAvailable(date, start, end,
                    StudySpaceService.MIN_CAPACITY, requiredAmenities(), requiredNoise());
            spacesTable.getItems().setAll(free);

            if (free.isEmpty()) {
                notification.showError("No available space matches that time and filters. Try fewer filters or another time.");
            } else {
                notification.showSuccess(free.size()
                        + (free.size() == 1 ? " space is free." : " spaces are free."));
            }
        } catch (RuntimeException refused) {
            spacesTable.getItems().clear();
            notification.showError(refused.getMessage());
        }
    }

    @FXML
    private void onBook() {
        User me = navigator.getSession().requireUser();
        StudySpace space = spacesTable.getSelectionModel().getSelectedItem();
        if (space == null) {
            notification.showError("Choose a space in the list first.");
            return;
        }
        RequestOption option = requestBox.getValue();
        if (option == null) {
            notification.showError("Choose an accepted request to book for.");
            return;
        }

        run(() -> reservations.createReservation(me, option.request().getId(), space.getId(),
                        InputValidator.requireDate(datePicker.getValue()),
                        InputValidator.requireTime(startField.getText()),
                        InputValidator.requireTime(endField.getText())),
                () -> {
                    refreshBookings(me);
                    onSearch();
                },
                "Booked " + space.getName() + ".");
    }

    @FXML
    private void onCancelBooking() {
        User me = navigator.getSession().requireUser();
        BookingRow row = bookingsTable.getSelectionModel().getSelectedItem();
        if (row == null) {
            notification.showError("Select a booking in the list first.");
            return;
        }
        run(() -> reservations.cancel(row.reservation().getId(), me),
                () -> refreshBookings(me), "Booking cancelled.");
    }

    private EnumSet<Amenity> requiredAmenities() {
        EnumSet<Amenity> required = EnumSet.noneOf(Amenity.class);
        if (whiteboardBox.isSelected()) required.add(Amenity.WHITEBOARD);
        if (projectorBox.isSelected()) required.add(Amenity.PROJECTOR);
        if (outletsBox.isSelected()) required.add(Amenity.POWER_OUTLETS);
        if (wifiBox.isSelected()) required.add(Amenity.WIFI);
        return required;
    }

    private NoiseLevel requiredNoise() {
        return switch (noiseBox.getSelectionModel().getSelectedIndex()) {
            case 1 -> NoiseLevel.QUIET;
            case 2 -> NoiseLevel.MODERATE;
            case 3 -> NoiseLevel.LIVELY;
            default -> null;
        };
    }

    @FXML
    private void onClearFilters() {
        whiteboardBox.setSelected(false);
        projectorBox.setSelected(false);
        outletsBox.setSelected(false);
        wifiBox.setSelected(false);
        noiseBox.getSelectionModel().selectFirst();
        onSearch();
    }

    private void showSpaceDetails(StudySpace space) {
        if (space == null) {
            selectedSpaceDetails.setText("Select a space to see full details.");
            return;
        }
        SpaceFeatures features = space.getFeatures();
        selectedSpaceDetails.setText(features.amenitiesText() + " | Noise: " + features.noiseLevel()
                + " | Condition: " + features.conditionText());
    }

    private void bindSpaceColumns() {
        amenitiesColumn.setCellValueFactory(cell -> text(cell.getValue().getFeatures().amenitiesText()));
        noiseColumn.setCellValueFactory(cell -> text(cell.getValue().getFeatures().noiseLevel().toString()));
        conditionColumn.setCellValueFactory(cell -> text(cell.getValue().getFeatures().conditionText()));
        spaceNameColumn.setCellValueFactory(cell -> text(cell.getValue().getName()));
        spaceLocationColumn.setCellValueFactory(cell -> text(cell.getValue().getLocation()));
        spaceSeatsColumn.setCellValueFactory(
                cell -> new SimpleIntegerProperty(cell.getValue().getCapacity()));
        spaceTypeColumn.setCellValueFactory(cell -> text(
                cell.getValue().getType() == SpaceType.CLASSROOM ? "Classroom" : "Huddle space"));
    }

    private void bindBookingColumns() {
        bookingSpaceColumn.setCellValueFactory(cell -> text(cell.getValue().spaceName()));
        bookingDateColumn.setCellValueFactory(
                cell -> text(cell.getValue().reservation().getDate().toString()));
        bookingWindowColumn.setCellValueFactory(cell -> text(hhmm(cell.getValue().reservation().getStart())
                + "–" + hhmm(cell.getValue().reservation().getEnd())));
        bookingRequestColumn.setCellValueFactory(cell -> text(cell.getValue().requestLabel()));
        bookingStatusColumn.setCellValueFactory(cell -> text(
                cell.getValue().reservation().isActive() ? "Active" : "Cancelled"));
    }

    private void refreshRequests(User me) {
        List<RequestOption> options = new ArrayList<>();
        for (TutoringRequest request : accepted(me)) {
            options.add(new RequestOption(request, labelFor(request, me)));
        }
        requestBox.getItems().setAll(options);
        bookButton.setDisable(options.isEmpty());
        if (options.isEmpty()) {
            bookButton.setTooltip(new Tooltip(
                    "Accept a request first — a space is booked for a partnership."));
        }
    }

    private void refreshBookings(User me) {
        List<BookingRow> rows = new ArrayList<>();
        for (Reservation reservation : reservations.listForUser(me.getId())) {
            StudySpace space = reservations.findSpace(reservation.getSpaceId());
            rows.add(new BookingRow(reservation,
                    space == null ? reservation.getSpaceId() : space.getName(),
                    requestLabel(reservation.getRequestId(), me)));
        }
        bookingsTable.getItems().setAll(rows);
        cancelButton.setDisable(true);
    }

    private List<TutoringRequest> accepted(User me) {
        List<TutoringRequest> both = new ArrayList<>();
        for (TutoringRequest request : requests.listSent(me.getId())) {
            if (request.getStatus() == RequestStatus.ACCEPTED) {
                both.add(request);
            }
        }
        for (TutoringRequest request : requests.listReceived(me.getId())) {
            if (request.getStatus() == RequestStatus.ACCEPTED) {
                both.add(request);
            }
        }
        return both;
    }

    private String labelFor(TutoringRequest request, User me) {
        String other = request.getStudentId().equals(me.getId())
                ? request.getTargetId() : request.getStudentId();
        return request.getSubjectCode() + " with " + requests.nameOf(other);
    }

    private String requestLabel(String requestId, User me) {
        for (TutoringRequest request : requests.requestsFor(me.getId())) {
            if (request.getId().equals(requestId)) {
                return labelFor(request, me);
            }
        }
        return requestId;
    }

    private void run(Runnable change, Runnable refresh, String successMessage) {
        try {
            change.run();
            refresh.run();
            notification.showSuccess(successMessage);
        } catch (RuntimeException refusal) {
            notification.showError(refusal.getMessage());
        }
    }

    private static String hhmm(LocalTime time) {
        return String.format("%02d:%02d", time.getHour(), time.getMinute());
    }

    private static Label placeholder(String message) {
        Label label = new Label(message);
        label.getStyleClass().add("hint-label");
        label.setWrapText(true);
        return label;
    }

    private static SimpleStringProperty text(String value) {
        return new SimpleStringProperty(value);
    }
}
