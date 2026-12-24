package edu.sit.tutoring.ui;

import java.io.IOException;
import java.net.URL;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import edu.sit.tutoring.model.enums.UserRole;
import edu.sit.tutoring.ui.theme.ThemeManager;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * The only place in the application that loads FXML (architecture rule 4) and the only place
 * that decides who may see which screen (FR-04).
 *
 * <p>Controllers ask for a screen by its route constant; they never build a loader, never see
 * a {@code Parent} and never set the stage title themselves. Keeping this in one class is what
 * makes the "no FXMLLoader outside here" rule checkable with a single grep — and, since Day 7,
 * what makes the role guard impossible to forget: every screen goes through
 * {@link #goTo(String, String)}, so there is no second door into the UI.
 */
public final class SceneNavigator {

    /** Routes. Kept here so no FXML path is written as a string literal anywhere else. */
    public static final String LOGIN = "/fxml/auth/login.fxml";
    public static final String REGISTER = "/fxml/auth/register.fxml";
    public static final String STUDENT_DASHBOARD = "/fxml/dashboard/student-dashboard.fxml";
    public static final String MENTOR_DASHBOARD = "/fxml/dashboard/mentor-dashboard.fxml";
    public static final String ADMIN_DASHBOARD = "/fxml/dashboard/admin-dashboard.fxml";
    public static final String PROFILE = "/fxml/profile/profile.fxml";

    public static final String TUTORING = "/fxml/tutoring.fxml";
    public static final String RESERVATIONS = "/fxml/reservations.fxml";

    public static final String APP_TITLE = "Student Peer Tutoring";

    private static final double WIDTH = 1120;
    private static final double HEIGHT = 740;

    /** Screens anyone may open, signed in or not. */
    private static final Set<String> PUBLIC_ROUTES = Set.of(LOGIN, REGISTER);

    /**
     * Route → the one role that owns it. A route in neither this map nor
     * {@link #PUBLIC_ROUTES} needs a session but no particular role, which is where Profile
     * sits until each role gets its own version.
     */
    private static final Map<String, UserRole> ROLE_ROUTES = Map.of(
            STUDENT_DASHBOARD, UserRole.STUDENT,
            MENTOR_DASHBOARD, UserRole.PEER_MENTOR,
            ADMIN_DASHBOARD, UserRole.ADMINISTRATOR);

    private final Stage stage;
    private final SessionContext session;

    /** Created once so that navigating swaps the root of one scene instead of stacking stages. */
    private Scene scene;

    /** A navigator with its own, empty session; for code that has no application yet. */
    public SceneNavigator(Stage stage) {
        this(stage, new SessionContext());
    }

    public SceneNavigator(Stage stage, SessionContext session) {
        this.stage = Objects.requireNonNull(stage, "stage");
        this.session = Objects.requireNonNull(session, "session");
    }

    public SessionContext getSession() {
        return session;
    }

    /**
     * Loads {@code fxmlPath} and makes it the visible screen, if the session may see it.
     *
     * <p>Each call builds a fresh view on purpose: a cached root would keep the previous
     * controller instance alive, so a login form revisited after a failed attempt would still
     * hold the old text and error message.
     *
     * <p>The guard sits at this boundary rather than in the controllers, so a screen cannot be
     * reached by forgetting a check. A protected route with nobody signed in returns to the
     * login form (FR-04), because the person cannot act on that error; a route owned by
     * another role throws, because that can only come from a mistake in the code.
     */
    public void goTo(String fxmlPath, String title) {
        Objects.requireNonNull(fxmlPath, "fxmlPath");

        if (!PUBLIC_ROUTES.contains(fxmlPath) && !session.isSignedIn()) {
            show(LOGIN, APP_TITLE);
            return;
        }

        UserRole owner = ROLE_ROUTES.get(fxmlPath);
        if (owner != null) {
            session.requireRole(owner);
        }

        if (TUTORING.equals(fxmlPath) && session.requireUser().getRole() == UserRole.ADMINISTRATOR) {
            throw new IllegalStateException("This screen is for tutoring participants.");
        }
        show(fxmlPath, title);
    }

    /**
     * Sends a signed-in account to the screen its role owns (FR-02).
     *
     * <p>The routing lives here, not in the login controller, for the same reason FXML
     * loading does: one place decides what a role may see, so a new entry point cannot
     * invent its own mapping.
     */
    public void goToDashboard(UserRole role) {
        Objects.requireNonNull(role, "role");
        goTo(dashboardRoute(role), titleFor(role));
    }

    public void goToAdminTab(String name) {
        session.requireRole(UserRole.ADMINISTRATOR);
        goToDashboard(UserRole.ADMINISTRATOR);
        javafx.scene.control.TabPane tabs = (javafx.scene.control.TabPane) scene.getRoot().lookup("#managementTabs");
        tabs.getTabs().stream().filter(tab -> name.equals(tab.getText())).findFirst()
                .ifPresent(tab -> tabs.getSelectionModel().select(tab));
    }

    /** The dashboard a role lands on; also what the sidebar marks as the active entry. */
    public static String dashboardRoute(UserRole role) {
        Objects.requireNonNull(role, "role");
        return switch (role) {
            case STUDENT -> STUDENT_DASHBOARD;
            case PEER_MENTOR -> MENTOR_DASHBOARD;
            case ADMINISTRATOR -> ADMIN_DASHBOARD;
        };
    }

    /**
     * Ends the session and returns to the login form (FR-04).
     *
     * <p>Clearing the session first is what makes logging out real: the guard reads
     * {@link SessionContext}, so any later attempt to open a protected route lands on the
     * login form even though the window was never closed.
     */
    public void logout() {
        session.signOut();
        show(LOGIN, APP_TITLE);
    }

    /**
     * Whether a route exists on the classpath today. The sidebar asks before offering a link,
     * so a screen scheduled for a later day is disabled instead of throwing
     * "FXML not found" when someone clicks it.
     */
    public boolean canNavigate(String fxmlPath) {
        return fxmlPath != null && SceneNavigator.class.getResource(fxmlPath) != null;
    }

    private void show(String fxmlPath, String title) {
        Parent root = load(fxmlPath);

        if (scene == null) {
            var bounds = javafx.stage.Screen.getPrimary().getVisualBounds();
            scene = new Scene(root, Math.min(WIDTH, bounds.getWidth() - 30),
                    Math.min(HEIGHT, bounds.getHeight() - 65));
            ThemeManager.applyTo(scene);
            stage.setScene(scene);
        } else {
            scene.setRoot(root);
        }

        stage.setTitle(title);
        if (!stage.isShowing()) {
            stage.show();
        }
    }

    private Parent load(String fxmlPath) {
        URL resource = SceneNavigator.class.getResource(fxmlPath);
        if (resource == null) {
            // Same reasoning as MainApp on Day 1: a missing FXML is a broken build and a
            // blank window tells nobody why, so it fails loudly and by name.
            throw new IllegalStateException("FXML not found on the classpath: " + fxmlPath);
        }

        FXMLLoader loader = new FXMLLoader(resource);
        loader.setControllerFactory(this::createController);
        try {
            return loader.load();
        } catch (IOException cause) {
            throw new IllegalStateException("Cannot load " + fxmlPath, cause);
        }
    }

    /**
     * Controllers that need to navigate declare a {@code SceneNavigator} constructor
     * parameter; the rest keep the default constructor. This is why no controller needs a
     * static reference to the stage or a global singleton.
     */
    private Object createController(Class<?> type) {
        try {
            return type.getConstructor(SceneNavigator.class).newInstance(this);
        } catch (NoSuchMethodException noInjectionConstructor) {
            try {
                return type.getConstructor().newInstance();
            } catch (ReflectiveOperationException cause) {
                throw new IllegalStateException("No usable constructor on " + type.getName(), cause);
            }
        } catch (ReflectiveOperationException cause) {
            throw new IllegalStateException("Cannot create controller " + type.getName(), cause);
        }
    }

    private static String titleFor(UserRole role) {
        return switch (role) {
            case STUDENT -> "Student dashboard";
            case PEER_MENTOR -> "Peer mentor dashboard";
            case ADMINISTRATOR -> "Administrator dashboard";
        };
    }
}
