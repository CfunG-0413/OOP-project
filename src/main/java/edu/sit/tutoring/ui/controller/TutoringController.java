package edu.sit.tutoring.ui.controller;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import edu.sit.tutoring.model.Subject;
import edu.sit.tutoring.model.TutoringRequest;
import edu.sit.tutoring.model.User;
import edu.sit.tutoring.model.enums.RequestStatus;
import edu.sit.tutoring.service.MatchingService;
import edu.sit.tutoring.service.ProfileService;
import edu.sit.tutoring.service.TutoringRequestService;
import edu.sit.tutoring.ui.SceneNavigator;
import edu.sit.tutoring.ui.component.MessageDialog;
import edu.sit.tutoring.ui.component.NotificationComponent;
import edu.sit.tutoring.ui.component.Sidebar;
import edu.sit.tutoring.util.InputValidator;
import edu.sit.tutoring.util.MatchResult;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Tutoring screen: find a match, send requests, answer requests.
 */
public final class TutoringController {

    private static final int MAX_MESSAGE_LENGTH = 300;

    private final SceneNavigator navigator;
    private final TutoringRequestService requests = new TutoringRequestService();
    private final MatchingService matching = new MatchingService();
    private final ProfileService profiles = new ProfileService();

    @FXML private Sidebar sidebar;
    @FXML private NotificationComponent notification;

    @FXML private ComboBox<String> matchSubjectBox;
    @FXML private ComboBox<String> matchDayBox;
    @FXML private TextField matchStartField;
    @FXML private TextField matchEndField;
    @FXML private TableView<MatchResult> matchTable;
    @FXML private TableColumn<MatchResult, String> matchNameColumn;
    @FXML private TableColumn<MatchResult, String> matchRoleColumn;
    @FXML private TableColumn<MatchResult, Number> matchScoreColumn;
    @FXML private TableColumn<MatchResult, String> matchReasonColumn;

    @FXML private TableView<RequestRow> sentTable;
    @FXML private TableColumn<RequestRow, String> sentToColumn;
    @FXML private TableColumn<RequestRow, String> sentSubjectColumn;
    @FXML private TableColumn<RequestRow, String> sentStatusColumn;
    @FXML private TableColumn<RequestRow, String> sentDateColumn;
    @FXML private TableColumn<RequestRow, String> sentMessageColumn;

    @FXML private TableView<RequestRow> receivedTable;
    @FXML private TableColumn<RequestRow, String> receivedFromColumn;
    @FXML private TableColumn<RequestRow, String> receivedSubjectColumn;
    @FXML private TableColumn<RequestRow, String> receivedStatusColumn;
    @FXML private TableColumn<RequestRow, String> receivedDateColumn;
    @FXML private TableColumn<RequestRow, String> receivedMessageColumn;
    @FXML private Button acceptButton;
    @FXML private Button rejectButton;

    @FXML private TableView<RequestRow> historyTable;
    @FXML private TableColumn<RequestRow, String> historyDirectionColumn;
    @FXML private TableColumn<RequestRow, String> historyWhoColumn;
    @FXML private TableColumn<RequestRow, String> historySubjectColumn;
    @FXML private TableColumn<RequestRow, String> historyStatusColumn;
    @FXML private TableColumn<RequestRow, String> historyDateColumn;

    private static final class RequestRow {

        private final TutoringRequest request;
        private final String counterpart;
        private final String direction;

        private RequestRow(TutoringRequest request, String counterpart, String direction) {
            this.request = request;
            this.counterpart = counterpart;
            this.direction = direction;
        }

        private TutoringRequest request() {
            return request;
        }

        private String counterpart() {
            return counterpart;
        }

        private String direction() {
            return direction;
        }
    }

    public TutoringController(SceneNavigator navigator) {
        this.navigator = navigator;
    }

    @FXML
    private void initialize() {
        User me = navigator.getSession().requireUser();
        sidebar.bind(navigator, me.getRole(), SceneNavigator.TUTORING);

        List<String> codes = new ArrayList<>();
        for (Subject subject : profiles.listSubjects()) {
            codes.add(subject.getCode());
        }
        matchSubjectBox.getItems().setAll(codes);

        matchDayBox.getItems().add("Any day");
        for (DayOfWeek day : DayOfWeek.values()) {
            matchDayBox.getItems().add(titleCase(day));
        }
        matchDayBox.getSelectionModel().selectFirst();
        matchStartField.setText("09:00");
        matchEndField.setText("17:00");

        bindMatchColumns();
        bindRequestColumns();

        matchTable.setPlaceholder(placeholder("No search yet — choose a subject and search."));
        sentTable.setPlaceholder(placeholder("No requests sent yet — find a match to get started."));
        receivedTable.setPlaceholder(placeholder("Nothing received yet."));
        historyTable.setPlaceholder(placeholder("No partnerships yet."));

        receivedTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, row) -> updateAnswerButtons(row));
        updateAnswerButtons(null);

        refreshLists(me);
    }

    @FXML
    private void onFindMatches() {
        try {
            String subject = matchSubjectBox.getValue();
            DayOfWeek day = selectedDay();
            LocalTime start = day == null ? null : InputValidator.requireTime(matchStartField.getText());
            LocalTime end = day == null ? null : InputValidator.requireTime(matchEndField.getText());

            List<MatchResult> matches = matching.findMatches(subject, day, start, end);
            matchTable.getItems().setAll(matches);

            if (matches.isEmpty()) {
                notification.showError("Nobody teaches that subject in that window. "
                        + "Try another day, or search by subject only.");
            } else {
                notification.showSuccess(matches.size()
                        + (matches.size() == 1 ? " match found." : " matches found."));
            }
        } catch (RuntimeException refused) {
            notification.showError(refused.getMessage());
        }
    }

    @FXML
    private void onSendRequest() {
        User me = navigator.getSession().requireUser();
        MatchResult selected = matchTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notification.showError("Choose a match in the list first.");
            return;
        }

        String subject = matchSubjectBox.getValue();
        String message = MessageDialog.ask(
                "To " + selected.fullName(), "", MAX_MESSAGE_LENGTH);
        if (message == null) {
            return;
        }
        final String typed = message;

        run(() -> {
            User target = requests.findUser(selected.userId());
            if (target == null) {
                throw new IllegalArgumentException("That account is no longer in the list.");
            }
            requests.createRequest(me, target, subject, typed);
        }, () -> refreshLists(me), "Request sent to " + selected.fullName() + ".");
    }

    @FXML
    private void onCancelRequest() {
        User me = navigator.getSession().requireUser();
        RequestRow row = sentTable.getSelectionModel().getSelectedItem();
        if (row == null) {
            notification.showError("Select a request in the list first.");
            return;
        }
        run(() -> requests.cancel(row.request().getId(), me),
                () -> refreshLists(me), "Request cancelled.");
    }

    @FXML
    private void onAcceptRequest() {
        answerSelected(RequestStatus.ACCEPTED);
    }

    @FXML
    private void onRejectRequest() {
        answerSelected(RequestStatus.REJECTED);
    }

    private void answerSelected(RequestStatus answer) {
        User me = navigator.getSession().requireUser();
        RequestRow row = receivedTable.getSelectionModel().getSelectedItem();
        if (row == null) {
            notification.showError("Select a request in the list first.");
            return;
        }
        run(() -> {
            if (answer == RequestStatus.ACCEPTED) {
                requests.accept(row.request().getId(), me);
            } else {
                requests.reject(row.request().getId(), me);
            }
        }, () -> refreshLists(me),
                answer == RequestStatus.ACCEPTED ? "Request accepted." : "Request rejected.");
    }

    private void bindMatchColumns() {
        matchNameColumn.setCellValueFactory(cell -> text(cell.getValue().fullName()));
        matchRoleColumn.setCellValueFactory(cell -> text(roleLabel(cell.getValue())));
        matchScoreColumn.setCellValueFactory(
                cell -> new SimpleIntegerProperty(cell.getValue().score()));
        matchReasonColumn.setCellValueFactory(cell -> text(cell.getValue().reason()));
    }

    private void bindRequestColumns() {
        sentToColumn.setCellValueFactory(cell -> text(cell.getValue().counterpart()));
        sentSubjectColumn.setCellValueFactory(cell -> text(cell.getValue().request().getSubjectCode()));
        sentStatusColumn.setCellValueFactory(cell -> text(statusText(cell.getValue().request())));
        sentDateColumn.setCellValueFactory(cell -> text(dateText(cell.getValue().request().getCreatedAt())));
        sentMessageColumn.setCellValueFactory(cell -> text(cell.getValue().request().getMessage()));

        receivedFromColumn.setCellValueFactory(cell -> text(cell.getValue().counterpart()));
        receivedSubjectColumn.setCellValueFactory(cell -> text(cell.getValue().request().getSubjectCode()));
        receivedStatusColumn.setCellValueFactory(cell -> text(statusText(cell.getValue().request())));
        receivedDateColumn.setCellValueFactory(cell -> text(dateText(cell.getValue().request().getCreatedAt())));
        receivedMessageColumn.setCellValueFactory(cell -> text(cell.getValue().request().getMessage()));

        historyDirectionColumn.setCellValueFactory(cell -> text(cell.getValue().direction()));
        historyWhoColumn.setCellValueFactory(cell -> text(cell.getValue().counterpart()));
        historySubjectColumn.setCellValueFactory(cell -> text(cell.getValue().request().getSubjectCode()));
        historyStatusColumn.setCellValueFactory(cell -> text(statusText(cell.getValue().request())));
        historyDateColumn.setCellValueFactory(
                cell -> text(dateText(cell.getValue().request().getRespondedAt())));
    }

    private void refreshLists(User me) {
        List<RequestRow> sent = new ArrayList<>();
        for (TutoringRequest request : requests.listSent(me.getId())) {
            sent.add(new RequestRow(request, requests.nameOf(request.getTargetId()), "Sent"));
        }
        sentTable.getItems().setAll(sent);

        List<RequestRow> received = new ArrayList<>();
        for (TutoringRequest request : requests.listReceived(me.getId())) {
            received.add(new RequestRow(request, requests.nameOf(request.getStudentId()), "Received"));
        }
        receivedTable.getItems().setAll(received);

        List<RequestRow> history = new ArrayList<>();
        for (TutoringRequest request : requests.requestsFor(me.getId())) {
            boolean mine = request.getStudentId().equals(me.getId());
            history.add(new RequestRow(request,
                    requests.nameOf(mine ? request.getTargetId() : request.getStudentId()),
                    mine ? "Sent" : "Received"));
        }
        historyTable.getItems().setAll(history);

        updateAnswerButtons(null);
    }

    private void updateAnswerButtons(RequestRow row) {
        boolean pending = row != null && row.request().isPending();
        acceptButton.setDisable(!pending);
        rejectButton.setDisable(!pending);
    }

    private DayOfWeek selectedDay() {
        int index = matchDayBox.getSelectionModel().getSelectedIndex();
        if (index <= 0) {
            return null;
        }
        return DayOfWeek.values()[index - 1];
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

    private static String statusText(TutoringRequest request) {
        return titleCase(request.getStatus());
    }

    private static String roleLabel(MatchResult result) {
        switch (result.role()) {
            case STUDENT:
                return "Student";
            case PEER_MENTOR:
                return "Peer mentor";
            case ADMINISTRATOR:
                return "Administrator";
            default:
                return result.role().name();
        }
    }

    private static String dateText(LocalDate date) {
        return date == null ? "—" : date.toString();
    }

    private static String titleCase(Enum<?> value) {
        String lower = value.name().toLowerCase();
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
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
