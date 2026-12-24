package edu.sit.tutoring.ui;

import java.util.Objects;
import java.util.Optional;

import edu.sit.tutoring.model.User;
import edu.sit.tutoring.model.enums.UserRole;

/**
 * Who is signed in right now (FR-04).
 *
 * <p>It is deliberately a plain object rather than a static singleton: {@code MainApp} owns
 * one instance for the life of the window, so "log out" is one call on one object and a test
 * can make a fresh, signed-out session without touching application state. Everything that
 * needs the current account — the {@link SceneNavigator} guard, the sidebar, the dashboard
 * greeting — asks the same instance.
 *
 * <p>The role checks are the small end of least privilege: a screen asks
 * {@link #requireRole(UserRole)} and gets an {@link IllegalStateException} rather than a
 * {@code boolean} it could ignore.
 */
public final class SessionContext {

    /** {@code null} means signed out; there is no "anonymous user" object to forget to check. */
    private User currentUser;

    /** Starts a session for an account that has just proved who it is. */
    public void start(User user) {
        this.currentUser = Objects.requireNonNull(user, "user");
    }

    public boolean isSignedIn() {
        return currentUser != null;
    }

    public Optional<User> currentUser() {
        return Optional.ofNullable(currentUser);
    }

    /**
     * @throws IllegalStateException when nobody is signed in
     */
    public User requireUser() {
        if (currentUser == null) {
            throw new IllegalStateException("No one is signed in.");
        }
        return currentUser;
    }

    public boolean hasRole(UserRole role) {
        Objects.requireNonNull(role, "role");
        return currentUser != null && currentUser.getRole() == role;
    }

    /**
     * The guard a screen passes before it is allowed to open.
     *
     * @throws IllegalStateException when this session does not hold {@code role} — including
     *                               when it holds nobody at all
     */
    public void requireRole(UserRole role) {
        Objects.requireNonNull(role, "role");
        if (!hasRole(role)) {
            throw new IllegalStateException("This account may not open an " + role + " screen.");
        }
    }

    /**
     * Ends the session. The account object itself is untouched — it belongs to the store,
     * not to the session — and the next screen that needs a user will find none.
     */
    public void signOut() {
        currentUser = null;
    }
}
