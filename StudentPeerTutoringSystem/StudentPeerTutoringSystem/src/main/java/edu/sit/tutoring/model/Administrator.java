package edu.sit.tutoring.model;

import java.time.LocalDate;

import edu.sit.tutoring.model.enums.UserRole;

/** Administrator account with an optional staff title. */
public final class Administrator extends User {

    private final String staffTitle;

    public Administrator(String id, String fullName, String username, String email,
                         String passwordSalt, String passwordHash, boolean active,
                         LocalDate createdAt, String staffTitle) {
        super(id, fullName, username, email, passwordSalt, passwordHash,
                UserRole.ADMINISTRATOR, active, createdAt);
        this.staffTitle = staffTitle == null ? "" : staffTitle;
    }

    @Override
    public String roleLabel() {
        return "Administrator";
    }

    public String getStaffTitle() {
        return staffTitle;
    }
}
