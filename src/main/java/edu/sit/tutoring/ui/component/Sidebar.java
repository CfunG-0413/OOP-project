package edu.sit.tutoring.ui.component;

import java.util.List;
import java.util.Objects;

import edu.sit.tutoring.model.enums.UserRole;
import edu.sit.tutoring.ui.SceneNavigator;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * The 220 px navigation column (blueprint 5): dark background, white labels, and one orange
 * left bar on the screen you are already looking at.
 *
 * <p>The entries are a function of the role — {@link #itemsFor(UserRole)} — so "a student
 * never sees the admin entries" is decided by one method that can be tested without a
 * window, rather than by whichever controller happened to hide a button.
 *
 * <p>Built in Java rather than from its own FXML for the same reason as
 * {@link AvailabilityEditor}: architecture rule 4 allows a loader only inside
 * {@link SceneNavigator}. A screen still hosts it declaratively, with {@code <Sidebar/>}.
 *
 * <p>An entry whose screen does not exist yet is listed but disabled. The blueprint's
 * navigation map is visible today while nothing clicks into a missing file.
 */
public final class Sidebar extends VBox {

    /** One line of the navigation map; a {@code null} route means "screen not built yet". */
    public record Item(String label, String route) {

        public boolean isAvailable() {
            return route != null;
        }
    }

    private final VBox itemBox = new VBox(4);
    private final Button logoutButton = new Button("Log out");

    public Sidebar() {
        getStyleClass().add("sidebar");

        Label wordmark = new Label("SIT · Peer Tutoring");
        wordmark.getStyleClass().add("sidebar-wordmark");
        wordmark.setWrapText(true);

        // Pushes the logout button to the bottom of the column whatever the role's list size.
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        logoutButton.getStyleClass().add("sidebar-button");
        logoutButton.setMaxWidth(Double.MAX_VALUE);
        logoutButton.setAlignment(Pos.CENTER_LEFT);

        itemBox.getStyleClass().add("sidebar-items");

        getChildren().addAll(wordmark, itemBox, spacer, logoutButton);
    }

    /**
     * Fills the column for a role and wires every click. Logging out goes through the
     * navigator because the session has to end before the login screen appears; a component
     * that only cleared its own labels would leave the guard satisfied.
     *
     * @param activeRoute the route of the screen being shown, marked with the orange bar
     */
    public void bind(SceneNavigator navigator, UserRole role, String activeRoute) {
        Objects.requireNonNull(navigator, "navigator");
        Objects.requireNonNull(role, "role");

        itemBox.getChildren().clear();
        for (Item item : itemsFor(role)) {
            itemBox.getChildren().add(buttonFor(navigator, item, activeRoute));
        }
        logoutButton.setOnAction(event -> navigator.logout());
    }

    /**
     * The navigation map, per role (blueprint 5). The administrator column swaps Tutoring and
     * Reservations for the four management screens; every role keeps Dashboard and Profile.
     */
    public static List<Item> itemsFor(UserRole role) {
        Objects.requireNonNull(role, "role");
        return switch (role) {
            case STUDENT, PEER_MENTOR -> List.of(
                    new Item("Dashboard", SceneNavigator.dashboardRoute(role)),
                    new Item("Profile", SceneNavigator.PROFILE),
                    new Item("Tutoring", SceneNavigator.TUTORING),
                    new Item("Reservations", SceneNavigator.RESERVATIONS));
            case ADMINISTRATOR -> List.of(
                    new Item("Dashboard", SceneNavigator.dashboardRoute(role)),
                    new Item("Profile", SceneNavigator.PROFILE),
                    new Item("Spaces", SceneNavigator.ADMIN_DASHBOARD),
                    new Item("Users", SceneNavigator.ADMIN_DASHBOARD),
                    new Item("Subjects", SceneNavigator.ADMIN_DASHBOARD),
                    new Item("All reservations", SceneNavigator.RESERVATIONS));
        };
    }

    private Button buttonFor(SceneNavigator navigator, Item item, String activeRoute) {
        Button button = new Button(item.label());
        button.getStyleClass().add("sidebar-button");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);

        if (!item.isAvailable() || !navigator.canNavigate(item.route())) {
            // Disabled rather than hidden: the person can see what the role will offer, and
            // nothing pretends to work.
            button.setDisable(true);
            button.setTooltip(new Tooltip("Not built yet"));
            return button;
        }

        if (SceneNavigator.ADMIN_DASHBOARD.equals(item.route()) && !item.label().equals("Dashboard")) {
            button.setOnAction(event -> navigator.goToAdminTab(item.label()));
            return button;
        }
        button.setOnAction(event -> navigator.goTo(item.route(), item.label()));
        if (item.route().equals(activeRoute)) {
            button.getStyleClass().add("sidebar-button-active");
        }
        return button;
    }
}
