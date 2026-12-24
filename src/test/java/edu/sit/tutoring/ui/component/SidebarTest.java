package edu.sit.tutoring.ui.component;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import edu.sit.tutoring.model.enums.UserRole;
import edu.sit.tutoring.ui.SceneNavigator;

/**
 * The navigation map per role (D7 done-criterion: "admin entries never render for a
 * student"). The entries are computed without building a window, so this is the same list the
 * sidebar turns into buttons.
 */
class SidebarTest {

    @Test
    void aStudentNeverSeesTheAdminEntries() {
        for (UserRole role : List.of(UserRole.STUDENT, UserRole.PEER_MENTOR)) {
            List<String> labels = labelsFor(role);

            for (String adminEntry : List.of("Spaces", "Users", "Subjects", "All reservations")) {
                assertFalse(labels.contains(adminEntry),
                        role + " must not be offered " + adminEntry);
            }
            assertTrue(labels.contains("Tutoring"));
            assertTrue(labels.contains("Reservations"));
        }
    }

    @Test
    void anAdministratorSeesTheManagementEntriesAndNoTutoringRoutes() {
        List<String> labels = labelsFor(UserRole.ADMINISTRATOR);

        assertEquals(List.of("Dashboard", "Profile", "Spaces", "Users", "Subjects",
                "All reservations"), labels);
        assertFalse(labels.contains("Tutoring"));
        assertFalse(labels.contains("Reservations"));
    }

    @Test
    void everyRoleStartsWithItsOwnDashboardAndKeepsProfile() {
        for (UserRole role : UserRole.values()) {
            List<Sidebar.Item> items = Sidebar.itemsFor(role);

            assertEquals(SceneNavigator.dashboardRoute(role), items.get(0).route());
            assertEquals("Dashboard", items.get(0).label());
            assertTrue(items.contains(new Sidebar.Item("Profile", SceneNavigator.PROFILE)));
        }
    }

    @Test
    void theEntriesThatExistTodayAreTheOnesThatCanBeOpened() {
        for (UserRole role : UserRole.values()) {
            for (Sidebar.Item item : Sidebar.itemsFor(role)) {
                if (item.isAvailable()) {
                    assertTrue(new SceneNavigatorProbe().exists(item.route()),
                            item.route() + " is offered but has no FXML");
                }
            }
        }
    }

    @Test
    void anEntryWithoutARouteIsMarkedUnavailable() {
        assertFalse(new Sidebar.Item("Tutoring", null).isAvailable());
        assertTrue(new Sidebar.Item("Profile", SceneNavigator.PROFILE).isAvailable());
    }

    @Test
    void askingForTheMapWithoutARoleIsRefused() {
        assertThrows(NullPointerException.class, () -> Sidebar.itemsFor(null));
    }

    private static List<String> labelsFor(UserRole role) {
        return Sidebar.itemsFor(role).stream().map(Sidebar.Item::label).toList();
    }

    /**
     * The FXML check without a {@code Stage}: {@code SceneNavigator.canNavigate} reads the
     * classpath, so it needs no window — this mirrors it rather than constructing a navigator,
     * which would need a toolkit.
     */
    private static final class SceneNavigatorProbe {

        boolean exists(String route) {
            return SceneNavigator.class.getResource(route) != null;
        }
    }
}
