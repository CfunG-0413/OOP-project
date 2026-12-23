package edu.sit.tutoring.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Objects;

import edu.sit.tutoring.data.DataManager;
import edu.sit.tutoring.model.PeerMentor;
import edu.sit.tutoring.model.Student;
import edu.sit.tutoring.model.User;
import edu.sit.tutoring.model.enums.UserRole;
import edu.sit.tutoring.util.InputValidator;
import edu.sit.tutoring.util.InvalidLoginException;
import edu.sit.tutoring.util.PasswordUtil;

/** Account rules: register, log in and change password. */
public final class AuthService {

    private final DataManager manager;

    public AuthService() {
        this(DataManager.getInstance());
    }

    public AuthService(DataManager manager) {
        this.manager = Objects.requireNonNull(manager, "manager");
    }

    public User register(String fullName, String username, String email, char[] password,
                         UserRole role, String program, int yearOfStudy) {
        Objects.requireNonNull(role, "role");

        String name = InputValidator.requireText(fullName, InputValidator.NAME_REQUIRED);
        String account = InputValidator.requireUsername(username);
        String address = InputValidator.requireEmail(email);
        InputValidator.requirePassword(password);

        if (manager.getData().findByUsername(account) != null) {
            throw new IllegalArgumentException(
                    "That username is already taken. Try another one.");
        }

        String salt = PasswordUtil.newSaltBase64();
        String hash = PasswordUtil.hash(password, salt);
        String id = manager.nextId(DataManager.ID_USER);
        LocalDate today = LocalDate.now();

        User user;
        switch (role) {
            case STUDENT:
                user = new Student(id, name, account, address, salt, hash, true, today,
                        InputValidator.requireText(program, InputValidator.PROGRAM_REQUIRED),
                        InputValidator.requireYear(yearOfStudy),
                        new ArrayList<>(), new ArrayList<>());
                break;
            case PEER_MENTOR:
                user = new PeerMentor(id, name, account, address, salt, hash, true,
                        today, new ArrayList<>(), null);
                break;
            case ADMINISTRATOR:
                throw new IllegalArgumentException(
                        "Administrator accounts are created by the school, not from this form.");
            default:
                throw new IllegalArgumentException("Unknown role " + role);
        }

        manager.getData().addUser(user);
        manager.saveUsers();
        return user;
    }

    public User login(String username, char[] password) {
        if (username == null || username.isBlank() || password == null || password.length == 0) {
            throw new InvalidLoginException();
        }

        User user = manager.getData().findByUsername(username);
        if (user == null) {
            throw new InvalidLoginException();
        }
        if (!PasswordUtil.verify(password, user.getPasswordSalt(), user.getPasswordHash())) {
            throw new InvalidLoginException();
        }
        if (!user.isActive()) {
            throw new InvalidLoginException(
                    "That account has been deactivated. Ask an administrator to reactivate it.");
        }
        return user;
    }

    public void changePassword(User user, char[] currentPassword, char[] newPassword) {
        Objects.requireNonNull(user, "user");

        if (!PasswordUtil.verify(currentPassword, user.getPasswordSalt(), user.getPasswordHash())) {
            throw new InvalidLoginException("Your current password is not correct.");
        }
        InputValidator.requirePassword(newPassword);

        String salt = PasswordUtil.newSaltBase64();
        user.changePassword(salt, PasswordUtil.hash(newPassword, salt));
        manager.saveUsers();
    }
}
