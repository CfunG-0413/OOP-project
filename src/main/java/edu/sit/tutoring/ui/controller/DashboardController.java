package edu.sit.tutoring.ui.controller;

import edu.sit.tutoring.model.User;
import edu.sit.tutoring.service.DashboardService;
import edu.sit.tutoring.ui.SceneNavigator;
import edu.sit.tutoring.ui.component.NotificationComponent;
import edu.sit.tutoring.ui.component.Sidebar;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

/**
 * Dashboard screen for students and mentors.
 */
public final class DashboardController {

    private final SceneNavigator navigator;
    private final DashboardService dashboardService = new DashboardService();

    @FXML private Sidebar sidebar;
    @FXML private Label greetingLabel;
    @FXML private FlowPane cardsBox;
    @FXML private NotificationComponent notification;

    public DashboardController(SceneNavigator navigator) {
        this.navigator = navigator;
    }

    @FXML
    private void initialize() {
        User user = navigator.getSession().requireUser();
        greetingLabel.setText("Signed in as " + user.getFullName() + " · " + user.roleLabel());
        sidebar.bind(navigator, user.getRole(), SceneNavigator.dashboardRoute(user.getRole()));
        showCards(user);
    }

    private void showCards(User user) {
        cardsBox.getChildren().clear();
        for (DashboardService.Card card : dashboardService.cardsFor(user)) {
            VBox box = new VBox(2);
            box.getStyleClass().add("stat-card");
            box.setPrefWidth(150);

            Label value = new Label(card.value());
            value.getStyleClass().add("stat-value");
            Label label = new Label(card.label());
            label.getStyleClass().add("stat-label");
            label.setWrapText(true);

            box.getChildren().addAll(value, label);
            cardsBox.getChildren().add(box);
        }
    }
}
