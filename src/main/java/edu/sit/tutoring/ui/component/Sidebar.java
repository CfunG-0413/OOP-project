package edu.sit.tutoring.ui.component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import edu.sit.tutoring.model.enums.UserRole;
import edu.sit.tutoring.ui.SceneNavigator;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Navigation column on the left side of the screen.
 */
public final class Sidebar extends VBox {

    public static final class Item {

        private final String label;
        private final String route;

        public Item(String label, String route) {
            this.label = label;
            this.route = route;
        }

        public String label() {
            return label;
        }

        public String route() {
            return route;
        }

        public boolean isAvailable() {
            return route != null;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Item)) {
                return false;
            }
            Item item = (Item) other;
            return label.equals(item.label) && Objects.equals(route, item.route);
        }

        @Override
        public int hashCode() {
            return Objects.hash(label, route);
        }
    }

    private final VBox itemBox = new VBox(4);
    private final Button logoutButton = new Button("Switch account");

    public Sidebar() {
        getStyleClass().add("sidebar");

        Label wordmark = new Label("SIT · Peer Tutoring");
        wordmark.getStyleClass().add("sidebar-wordmark");
        wordmark.setWrapText(true);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        logoutButton.getStyleClass().add("sidebar-button");
        logoutButton.setMaxWidth(Double.MAX_VALUE);
        logoutButton.setAlignment(Pos.CENTER_LEFT);
        logoutButton.setTooltip(new Tooltip("Sign out and return to the login screen"));

        itemBox.getStyleClass().add("sidebar-items");

        getChildren().addAll(wordmark, itemBox, spacer, logoutButton);
    }

    public void bind(SceneNavigator navigator, UserRole role, String activeRoute) {
        Objects.requireNonNull(navigator, "navigator");
        Objects.requireNonNull(role, "role");

        itemBox.getChildren().clear();
        for (Item item : itemsFor(role)) {
            itemBox.getChildren().add(buttonFor(navigator, role, item, activeRoute));
        }
        logoutButton.setOnAction(event -> navigator.logout());
    }

    public static List<Item> itemsFor(UserRole role) {
        Objects.requireNonNull(role, "role");
        List<Item> items = new ArrayList<>();
        items.add(new Item("Dashboard", SceneNavigator.dashboardRoute(role)));
        items.add(new Item("Profile", SceneNavigator.PROFILE));
        if (role == UserRole.ADMINISTRATOR) {
            items.add(new Item("Spaces", SceneNavigator.ADMIN_DASHBOARD));
            items.add(new Item("Users", SceneNavigator.ADMIN_DASHBOARD));
            items.add(new Item("Subjects", SceneNavigator.ADMIN_DASHBOARD));
            items.add(new Item("All reservations", SceneNavigator.ADMIN_DASHBOARD));
        } else {
            items.add(new Item("Tutoring", SceneNavigator.TUTORING));
            items.add(new Item("Reservations", SceneNavigator.RESERVATIONS));
        }
        return items;
    }

    private Button buttonFor(SceneNavigator navigator, UserRole role, Item item, String activeRoute) {
        Button button = new Button(item.label());
        button.getStyleClass().add("sidebar-button");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);

        if (!item.isAvailable() || !navigator.canNavigate(item.route())) {
            button.setDisable(true);
            button.setTooltip(new Tooltip("Not ready"));
            return button;
        }

        boolean adminTab = role == UserRole.ADMINISTRATOR
                && SceneNavigator.ADMIN_DASHBOARD.equals(item.route());

        if (adminTab) {
            button.setOnAction(event -> navigator.openAdminTab(item.label()));
        } else {
            String title = SceneNavigator.titleForRoute(item.route());
            button.setOnAction(event -> navigator.goTo(item.route(),
                    title == null ? item.label() : title));
        }

        boolean active = adminTab
                ? SceneNavigator.ADMIN_DASHBOARD.equals(activeRoute) && "Dashboard".equals(item.label())
                : item.route().equals(activeRoute);
        if (active) {
            button.getStyleClass().add("sidebar-button-active");
        }
        return button;
    }

    /** Highlights one sidebar button, for example the admin dashboard tab that is open. */
    public void setActiveItem(String label) {
        for (Node node : itemBox.getChildren()) {
            if (node instanceof Button) {
                Button button = (Button) node;
                button.getStyleClass().remove("sidebar-button-active");
                if (button.getText().equals(label)) {
                    button.getStyleClass().add("sidebar-button-active");
                }
            }
        }
    }
}
