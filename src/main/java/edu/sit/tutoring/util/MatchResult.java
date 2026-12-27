package edu.sit.tutoring.util;

import java.util.Objects;

import edu.sit.tutoring.model.enums.UserRole;

/** One result of a mentor or study partner search. */
public final class MatchResult {

    private final String userId;
    private final String fullName;
    private final UserRole role;
    private final int score;
    private final String reason;

    public MatchResult(String userId, String fullName, UserRole role, int score, String reason) {
        this.userId = Objects.requireNonNull(userId, "userId");
        this.fullName = Objects.requireNonNull(fullName, "fullName");
        this.role = Objects.requireNonNull(role, "role");
        this.score = score;
        this.reason = Objects.requireNonNull(reason, "reason");
    }

    public String userId() {
        return userId;
    }

    public String fullName() {
        return fullName;
    }

    public UserRole role() {
        return role;
    }

    public int score() {
        return score;
    }

    public String reason() {
        return reason;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof MatchResult)) {
            return false;
        }
        MatchResult result = (MatchResult) other;
        return score == result.score
                && userId.equals(result.userId)
                && fullName.equals(result.fullName)
                && role == result.role
                && reason.equals(result.reason);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, fullName, role, score, reason);
    }
}
