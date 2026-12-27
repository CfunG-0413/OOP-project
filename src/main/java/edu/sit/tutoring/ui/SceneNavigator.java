package edu.sit.tutoring.ui;

import java.io.IOException;
import java.net.URL;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import edu.sit.tutoring.model.enums.UserRole;
import edu.sit.tutoring.ui.controller.AdminDashboardController;
import edu.sit.tutoring.ui.controller.DashboardController;
import edu.sit.tutoring.ui.controller.LoginController;
import edu.sit.tutoring.ui.controller.ProfileController;
import edu.sit.tutoring.ui.controller.RegisterController;
import edu.sit.tutoring.ui.controller.ReservationController;
import edu.sit.tutoring.ui.controller.TutoringController;
import edu.sit.tutoring.ui.theme.ThemeManager;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Loads FXML files and opens screens.
 * It also checks that the signed-in user may open the screen.
 */
public final class SceneNavigator {

    public static final String LOGIN = "/fxml/auth/login.fxml";
    public static final String REGISTER = "/fxml/auth/register.fxml";
    public static final String STUDENT_DASHBOARD = "/fxml/dashboard/student-dashboard.fxml";
    public static final String MENTOR_DASHBOARD = "/fxml/dashboard/mentor-dashboard.fxml";
    public static final String ADMIN_DASHBOARD = "/fxml/dashboard/admin-dashboard.fxml";
    public static final String PROFILE = "/fxml/profile/profile.fxml";
    public static final String TUTORING = "/fxml/tutoring/tutoring.fxml";
    public static final String RESERVATIONS = "/fxml/reservation/reservation.fxml";

    public static final String APP_TITLE = "Student Peer Tutoring";

    private static final double WIDTH = 900;
    private static final double HEIGHT = 600;

    private static final Set<String> PUBLIC_ROUTES = new HashSet<>();
    private static final Map<String, UserRole> ROLE_ROUTES = new HashMap<>();

    static {
        PUBLIC_ROUTES.add(LOGIN);
        PUBLIC_ROUTES.add(REGISTER);

        ROLE_ROUTES.put(STUDENT_DASHBOARD, UserRole.STUDENT);
        ROLE_ROUTES.put(MENTOR_DASHBOARD, UserRole.PEER_MENTOR);
        ROLE_ROUTES.put(ADMIN_DASHBOARD, UserRole.ADMINISTRATOR);
    }

    private final Stage stage;
    private final SessionContext session;
    private Scene scene;
    private String adminTab;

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

        show(fxmlPath, title);
    }

    public void goToDashboard(UserRole role) {
        Objects.requireNonNull(role, "role");
        goTo(dashboardRoute(role), titleFor(role));
    }

    public static String dashboardRoute(UserRole role) {
        Objects.requireNonNull(role, "role");
        switch (role) {
            case STUDENT:
                return STUDENT_DASHBOARD;
            case PEER_MENTOR:
                return MENTOR_DASHBOARD;
            case ADMINISTRATOR:
                return ADMIN_DASHBOARD;
            default:
                throw new IllegalArgumentException("Unknown role " + role);
        }
    }

    public void openAdminTab(String tabLabel) {
        adminTab = tabLabel;
        goTo(ADMIN_DASHBOARD, "Administrator dashboard");
    }

    public String takeAdminTab() {
        String tab = adminTab;
        adminTab = null;
        return tab;
    }

    public void logout() {
        adminTab = null;
        session.signOut();
        show(LOGIN, APP_TITLE);
    }

    public boolean canNavigate(String fxmlPath) {
        return fxmlPath != null && SceneNavigator.class.getResource(fxmlPath) != null;
    }

    private void show(String fxmlPath, String title) {
        Parent root = load(fxmlPath);

        if (scene == null) {
            scene = new Scene(root, WIDTH, HEIGHT);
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
            throw new IllegalStateException("FXML not found on the classpath: " + fxmlPath);
        }

        FXMLLoader loader = new FXMLLoader(resource);
        loader.setControllerFactory(type -> createController(type));
        try {
            return loader.load();
        } catch (IOException cause) {
            throw new IllegalStateException("Cannot load " + fxmlPath, cause);
        }
    }

    private Object createController(Class<?> type) {
        if (type == LoginController.class) {
            return new LoginController(this);
        }
        if (type == RegisterController.class) {
            return new RegisterController(this);
        }
        if (type == DashboardController.class) {
            return new DashboardController(this);
        }
        if (type == AdminDashboardController.class) {
            return new AdminDashboardController(this);
        }
        if (type == ProfileController.class) {
            return new ProfileController(this);
        }
        if (type == TutoringController.class) {
            return new TutoringController(this);
        }
        if (type == ReservationController.class) {
            return new ReservationController(this);
        }
        throw new IllegalStateException("Unknown controller: " + type.getName());
    }

    private static String titleFor(UserRole role) {
        switch (role) {
            case STUDENT:
                return "Student dashboard";
            case PEER_MENTOR:
                return "Peer mentor dashboard";
            case ADMINISTRATOR:
                return "Administrator dashboard";
            default:
                return APP_TITLE;
        }
    }

    public static String titleForRoute(String fxmlPath) {
        if (TUTORING.equals(fxmlPath)) {
            return "Tutoring";
        }
        if (RESERVATIONS.equals(fxmlPath)) {
            return "Reservations";
        }
        return null;
    }
}
