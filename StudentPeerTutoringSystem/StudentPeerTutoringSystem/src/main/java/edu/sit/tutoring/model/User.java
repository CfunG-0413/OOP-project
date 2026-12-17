package edu.sit.tutoring.model;

import java.time.LocalDate;
import java.util.Objects;

import edu.sit.tutoring.model.enums.UserRole;

/** Fields shared by the three account types. */
public abstract class User {

    private final String id;
    private String fullName;
    private final String username;
    private String email;
    private String passwordSalt;
    private String passwordHash;
    private final UserRole role;
    private final LocalDate createdAt;
    private boolean active;

    protected User(String id, String fullName, String username, String email,
                   String passwordSalt, String passwordHash, UserRole role,
                   boolean active, LocalDate createdAt) {
        this.id = ModelChecks.requireText(id, "id");
        this.fullName = ModelChecks.requireText(fullName, "fullName");
        this.username = ModelChecks.requireText(username, "username");
        this.email = ModelChecks.requireText(email, "email");
        this.passwordSalt = ModelChecks.requireText(passwordSalt, "passwordSalt");
        this.passwordHash = ModelChecks.requireText(passwordHash, "passwordHash");
        this.role = Objects.requireNonNull(role, "role");
        this.active = active;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public abstract String roleLabel();

    public String getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordSalt() {
        return passwordSalt;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public UserRole getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }

    public LocalDate getCreatedAt() {
        return createdAt;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public void updateContact(String newFullName, String newEmail) {
        this.fullName = ModelChecks.requireText(newFullName, "fullName");
        this.email = ModelChecks.requireText(newEmail, "email");
    }

    public void changePassword(String newSalt, String newHash) {
        this.passwordSalt = ModelChecks.requireText(newSalt, "passwordSalt");
        this.passwordHash = ModelChecks.requireText(newHash, "passwordHash");
    }

    @Override
    public String toString() {
        return roleLabel() + "{" + id + ", " + username + ", active=" + active + "}";
    }
}
