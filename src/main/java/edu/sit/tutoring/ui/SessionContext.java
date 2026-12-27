package edu.sit.tutoring.ui;

import java.util.Objects;

import edu.sit.tutoring.model.User;
import edu.sit.tutoring.model.enums.UserRole;

/**
 * Keeps the user who is signed in now.
 */
public final class SessionContext {

    private User currentUser;
    private int skippedRows;

    public void noteSkippedRows(int count) {
        this.skippedRows = Math.max(0, count);
    }

    public int takeSkippedRows() {
        int count = skippedRows;
        skippedRows = 0;
        return count;
    }

    public void start(User user) {
        this.currentUser = Objects.requireNonNull(user, "user");
    }

    public boolean isSignedIn() {
        return currentUser != null;
    }

    public User currentUser() {
        return currentUser;
    }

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

    public void requireRole(UserRole role) {
        Objects.requireNonNull(role, "role");
        if (!hasRole(role)) {
            throw new IllegalStateException("This account may not open an " + role + " screen.");
        }
    }

    public void signOut() {
        currentUser = null;
    }
}
