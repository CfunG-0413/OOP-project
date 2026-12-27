package edu.sit.tutoring.ui.component;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import edu.sit.tutoring.model.enums.UserRole;
import edu.sit.tutoring.ui.SceneNavigator;
import org.junit.jupiter.api.function.Executable;
import java.util.ArrayList;
import java.util.Arrays;

/**
 * The navigation map per role (D7 done-criterion: "admin entries never render for a
 * student"). The entries are computed without building a window, so this is the same list the
 * sidebar turns into buttons.
 */
class SidebarTest {

    @Test
    void aStudentNeverSeesTheAdminEntries() {
        for (UserRole role : Arrays.asList(UserRole.STUDENT, UserRole.PEER_MENTOR)) {
            List<String> labels = labelsFor(role);

            for (String adminEntry : Arrays.asList("Spaces", "Users", "Subjects", "All reservations")) {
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

        assertEquals(Arrays.asList("Dashboard", "Profile", "Spaces", "Users", "Subjects",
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
        assertThrows(NullPointerException.class, new Executable() {
            @Override
            public void execute() {
                Sidebar.itemsFor(null);
            }
        });
    }

    private static List<String> labelsFor(UserRole role) {
        List<String> labels = new ArrayList<>();
        for (Sidebar.Item item : Sidebar.itemsFor(role)) {
            labels.add(item.label());
        }
        return labels;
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
