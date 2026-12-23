package edu.sit.tutoring.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import edu.sit.tutoring.data.DataManager;
import edu.sit.tutoring.model.Subject;
import edu.sit.tutoring.model.TutoringRequest;
import edu.sit.tutoring.model.User;
import edu.sit.tutoring.model.enums.RequestStatus;
import edu.sit.tutoring.util.InputValidator;

/** Request rules: create, accept, reject, cancel and list requests. */
public final class TutoringRequestService {

    private static final int MAX_MESSAGE_LENGTH = 300;

    private final DataManager manager;
    private final Clock clock;

    public TutoringRequestService() {
        this(DataManager.getInstance(), Clock.systemDefaultZone());
    }

    public TutoringRequestService(DataManager manager) {
        this(manager, Clock.systemDefaultZone());
    }

    public TutoringRequestService(DataManager manager, Clock clock) {
        this.manager = Objects.requireNonNull(manager, "manager");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public TutoringRequest createRequest(User sender, User target, String subjectCode, String message) {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(target, "target");

        if (sender.getId().equals(target.getId())) {
            throw new IllegalArgumentException("You cannot send a request to yourself.");
        }
        if (!target.isActive()) {
            throw new IllegalArgumentException(
                    "That account is deactivated, so it cannot receive requests.");
        }

        String code = requireCatalogued(subjectCode);
        String text = requireMessage(message);

        for (TutoringRequest existing : manager.getData().getRequests()) {
            if (existing.isPending()
                    && existing.getStudentId().equals(sender.getId())
                    && existing.getTargetId().equals(target.getId())
                    && existing.getSubjectCode().equalsIgnoreCase(code)) {
                throw new IllegalArgumentException(
                        "You already have a pending request to " + target.getFullName()
                                + " about " + code + ".");
            }
        }

        TutoringRequest request = new TutoringRequest(manager.nextId(DataManager.ID_REQUEST),
                sender.getId(), target.getId(), code, text, RequestStatus.PENDING,
                today(), null);

        manager.getData().addRequest(request);
        manager.saveRequests();
        return request;
    }

    public TutoringRequest accept(String requestId, User recipient) {
        return respond(requestId, recipient, RequestStatus.ACCEPTED);
    }

    public TutoringRequest reject(String requestId, User recipient) {
        return respond(requestId, recipient, RequestStatus.REJECTED);
    }

    public TutoringRequest cancel(String requestId, User sender) {
        TutoringRequest request = require(requestId);
        Objects.requireNonNull(sender, "sender");

        if (!request.getStudentId().equals(sender.getId())) {
            throw new IllegalArgumentException("Only the person who sent a request can cancel it.");
        }
        requirePending(request, "cancel");

        request.cancel(today());
        manager.saveRequests();
        return request;
    }

    private TutoringRequest respond(String requestId, User recipient, RequestStatus answer) {
        TutoringRequest request = require(requestId);
        Objects.requireNonNull(recipient, "recipient");

        if (!request.getTargetId().equals(recipient.getId())) {
            throw new IllegalArgumentException(
                    "Only the person the request was sent to can answer it.");
        }
        requirePending(request, answer == RequestStatus.ACCEPTED ? "accept" : "reject");

        request.respond(answer, today());
        manager.saveRequests();
        return request;
    }

    public List<TutoringRequest> listSent(String userId) {
        List<TutoringRequest> mine = new ArrayList<>();
        for (TutoringRequest request : manager.getData().getRequests()) {
            if (request.getStudentId().equals(userId)) {
                mine.add(request);
            }
        }
        return sorted(mine);
    }

    public List<TutoringRequest> listReceived(String userId) {
        List<TutoringRequest> mine = new ArrayList<>();
        for (TutoringRequest request : manager.getData().getRequests()) {
            if (request.getTargetId().equals(userId)) {
                mine.add(request);
            }
        }
        return sorted(mine);
    }

    public List<TutoringRequest> requestsFor(String userId) {
        List<TutoringRequest> mine = new ArrayList<>();
        for (TutoringRequest request : manager.getData().getRequests()) {
            if (request.getStudentId().equals(userId) || request.getTargetId().equals(userId)) {
                mine.add(request);
            }
        }
        return sorted(mine);
    }

    public User findUser(String userId) {
        if (userId == null) {
            return null;
        }
        for (User user : manager.getData().getUsers()) {
            if (user.getId().equals(userId)) {
                return user;
            }
        }
        return null;
    }

    public String nameOf(String userId) {
        User user = findUser(userId);
        if (user == null) {
            return userId;
        }
        return user.getFullName();
    }

    public TutoringRequest findById(String requestId) {
        if (requestId == null) {
            return null;
        }
        for (TutoringRequest request : manager.getData().getRequests()) {
            if (request.getId().equals(requestId)) {
                return request;
            }
        }
        return null;
    }

    private TutoringRequest require(String requestId) {
        TutoringRequest request = findById(requestId);
        if (request == null) {
            throw new IllegalArgumentException("That request is no longer in the list.");
        }
        return request;
    }

    private static void requirePending(TutoringRequest request, String action) {
        if (!request.isPending()) {
            throw new IllegalArgumentException(
                    "This request is already " + request.getStatus().name().toLowerCase()
                            + ", so it cannot be " + action + "ed.");
        }
    }

    /** Newest first; same-day requests are ordered by id. */
    private static List<TutoringRequest> sorted(List<TutoringRequest> requests) {
        requests.sort((left, right) -> {
            if (!left.getCreatedAt().equals(right.getCreatedAt())) {
                return right.getCreatedAt().compareTo(left.getCreatedAt());
            }
            return right.getId().compareTo(left.getId());
        });
        return List.copyOf(requests);
    }

    private String requireCatalogued(String subjectCode) {
        String requested = InputValidator.requireText(subjectCode, "Choose a subject first.");
        for (Subject subject : manager.getData().getSubjects()) {
            if (subject.getCode().equalsIgnoreCase(requested)) {
                return subject.getCode();
            }
        }
        throw new IllegalArgumentException(
                "That subject is not in the catalogue, so nobody can be asked about it.");
    }

    private static String requireMessage(String message) {
        String text = message == null ? "" : message.trim();
        if (text.length() > MAX_MESSAGE_LENGTH) {
            throw new IllegalArgumentException(
                    "Keep your message to " + MAX_MESSAGE_LENGTH + " characters or fewer.");
        }
        return text;
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
