package edu.sit.tutoring.data;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import edu.sit.tutoring.model.Administrator;
import edu.sit.tutoring.model.AvailabilitySlot;
import edu.sit.tutoring.model.PeerMentor;
import edu.sit.tutoring.model.Reservation;
import edu.sit.tutoring.model.Student;
import edu.sit.tutoring.model.StudySpace;
import edu.sit.tutoring.model.SpaceFeatures;
import edu.sit.tutoring.model.SpaceFeatures.Amenity;
import edu.sit.tutoring.model.SpaceFeatures.NoiseLevel;
import edu.sit.tutoring.model.Subject;
import edu.sit.tutoring.model.TutoringRequest;
import edu.sit.tutoring.model.User;
import edu.sit.tutoring.model.enums.RequestStatus;
import edu.sit.tutoring.model.enums.ReservationStatus;
import edu.sit.tutoring.model.enums.SpaceType;
import edu.sit.tutoring.model.enums.UserRole;
import edu.sit.tutoring.util.CsvUtil;
import edu.sit.tutoring.util.DataAccessException;

public final class DataManager {
// ID Constants
    public static final String ID_USER = "U";
    public static final String ID_SPACE = "SP";
    public static final String ID_SLOT = "SL";
    public static final String ID_REQUEST = "RQ";
    public static final String ID_RESERVATION = "RS";
// CSV column definitions: the structure of CSV file
    private static final List<String> USER_COLUMNS = Arrays.asList(
            "id", "role", "fullName", "username", "email", "salt", "hash", "active",
            "program", "yearOfStudy", "staffTitle", "teachSubjects", "learnSubjects",
            "mentorSubjects", "createdAt");
    private static final List<String> SUBJECT_COLUMNS = Arrays.asList("code", "name");
    private static final List<String> LEGACY_SPACE_COLUMNS = Arrays.asList(
            "id", "name", "location", "capacity", "type", "active");
    private static final List<String> SPACE_COLUMNS = Arrays.asList(
            "id", "name", "location", "capacity", "type", "active", "amenities", "noiseLevel", "conditionNote");
    private static final List<String> SLOT_COLUMNS = Arrays.asList(
            "slotId", "ownerType", "ownerId", "dayOfWeek", "startTime", "endTime");
    private static final List<String> REQUEST_COLUMNS = Arrays.asList(
            "id", "studentId", "targetId", "subjectCode", "message", "status",
            "createdAt", "respondedAt");
    private static final List<String> RESERVATION_COLUMNS = Arrays.asList(
            "id", "requestId", "spaceId", "reservedById", "date", "startTime", "endTime",
            "status", "createdAt");
// Instance Variables: creating references to DataPaths  and AppData
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DataManager INSTANCE = new DataManager(new DataPaths());

    private final DataPaths paths;
    private final AppData data = new AppData();

// Constructors and Getters
    public DataManager(DataPaths paths) {
        this.paths = Objects.requireNonNull(paths, "paths");
    }

    public static DataManager getInstance() {
        return INSTANCE;
    }

    public AppData getData() {
        return data;
    }

    public DataPaths getPaths() {
        return paths;
    }

    // Reads every file. Returns how many bad rows were skipped.
    public int loadAll() {
        paths.ensureDataDir();
        data.clear();

        int skipped = 0;
        skipped += loadSubjects();
        skipped += loadUsers();
        skipped += loadSpaces();
        skipped += loadAvailability();
        skipped += loadRequests();
        skipped += loadReservations();

        data.rebuildUsernameIndex();
        observeIds();
        return skipped;
    }

    /** Adds demo data only when every list is empty. */
    public boolean seedIfEmpty() {
        boolean empty = data.getUsers().isEmpty()
                && data.getSubjects().isEmpty()
                && data.getSpaces().isEmpty()
                && data.getRequests().isEmpty()
                && data.getReservations().isEmpty();
        if (!empty) {
            return false;
        }
        SeedData.populate(data);
        saveAll();
        return true;
    }

    /** Adds the demo administrator when no administrator account exists. */
    public boolean ensureAdministrator() {
        if (!SeedData.ensureAdministrator(data)) {
            return false;
        }
        saveUsers();
        return true;
    }

    public void saveAll() {
        saveUsers();
        saveSubjects();
        saveSpaces();
        saveAvailability();
        saveRequests();
        saveReservations();
    }

    public String nextId(String prefix) {
        return data.nextId(prefix);
    }

// Saving Methods
    public void saveUsers() {
        List<String> rows = new ArrayList<>();
        for (User user : data.getUsers()) {
            rows.add(CsvUtil.formatLine(userRow(user)));
        }
        write(paths.usersFile(), USER_COLUMNS, rows);
    }

    public void saveSubjects() {
        List<String> rows = new ArrayList<>();
        for (Subject subject : data.getSubjects()) {
            rows.add(CsvUtil.formatLine(Arrays.asList(subject.getCode(), subject.getName())));
        }
        write(paths.subjectsFile(), SUBJECT_COLUMNS, rows);
    }

    public void saveSpaces() {
        List<String> rows = new ArrayList<>();
        for (StudySpace space : data.getSpaces()) {
            rows.add(CsvUtil.formatLine(Arrays.asList(
                    space.getId(),
                    space.getName(),
                    space.getLocation(),
                    Integer.toString(space.getCapacity()),
                    space.getType().name(),
                    Boolean.toString(space.isActive()),
                    space.getFeatures().amenities().stream().map(Amenity::name).collect(Collectors.joining("|")),
                    space.getFeatures().noiseLevel().name(),
                    space.getFeatures().conditionNote())));
        }
        write(paths.spacesFile(), SPACE_COLUMNS, rows);
    }

    public void saveAvailability() {
        List<String> rows = new ArrayList<>();
        for (User user : data.getUsers()) {
            if (user instanceof PeerMentor) {
                PeerMentor mentor = (PeerMentor) user;
                for (AvailabilitySlot slot : mentor.getAvailability()) {
                    rows.add(CsvUtil.formatLine(slotRow(slot)));
                }
            }
        }
        for (StudySpace space : data.getSpaces()) {
            for (AvailabilitySlot slot : space.getSlots()) {
                rows.add(CsvUtil.formatLine(slotRow(slot)));
            }
        }
        write(paths.availabilityFile(), SLOT_COLUMNS, rows);
    }

    public void saveRequests() {
        List<String> rows = new ArrayList<>();
        for (TutoringRequest request : data.getRequests()) {
            rows.add(CsvUtil.formatLine(Arrays.asList(
                    request.getId(),
                    request.getStudentId(),
                    request.getTargetId(),
                    request.getSubjectCode(),
                    request.getMessage(),
                    request.getStatus().name(),
                    request.getCreatedAt().toString(),
                    request.getRespondedAt() == null ? "" : request.getRespondedAt().toString())));
        }
        write(paths.requestsFile(), REQUEST_COLUMNS, rows);
    }

    public void saveReservations() {
        List<String> rows = new ArrayList<>();
        for (Reservation reservation : data.getReservations()) {
            rows.add(CsvUtil.formatLine(Arrays.asList(
                    reservation.getId(),
                    reservation.getRequestId(),
                    reservation.getSpaceId(),
                    reservation.getReservedById(),
                    reservation.getDate().toString(),
                    reservation.getStart().format(TIME),
                    reservation.getEnd().format(TIME),
                    reservation.getStatus().name(),
                    reservation.getCreatedAt().toString())));
        }
        write(paths.reservationsFile(), RESERVATION_COLUMNS, rows);
    }

    private List<String> userRow(User user) {
        String program = "";
        String yearOfStudy = "";
        String staffTitle = "";
        String teachSubjects = "";
        String learnSubjects = "";
        String mentorSubjects = "";

        if (user instanceof Student) {
            Student student = (Student) user;
            program = student.getProgram();
            yearOfStudy = Integer.toString(student.getYearOfStudy());
            teachSubjects = String.join("|", student.getTeachSubjects());
            learnSubjects = String.join("|", student.getLearnSubjects());
        } else if (user instanceof PeerMentor) {
            PeerMentor mentor = (PeerMentor) user;
            mentorSubjects = String.join("|", mentor.getMentorSubjects());
        } else if (user instanceof Administrator) {
            Administrator administrator = (Administrator) user;
            staffTitle = administrator.getStaffTitle();
        }

        return Arrays.asList(user.getId(), user.getRole().name(), user.getFullName(),
                user.getUsername(), user.getEmail(), user.getPasswordSalt(),
                user.getPasswordHash(), Boolean.toString(user.isActive()),
                program, yearOfStudy, staffTitle, teachSubjects, learnSubjects,
                mentorSubjects, user.getCreatedAt().toString());
    }

    private static List<String> slotRow(AvailabilitySlot slot) {
        return Arrays.asList(slot.getId(), slot.getOwnerType(), slot.getOwnerId(),
                slot.getDay().name(), slot.getStart().format(TIME), slot.getEnd().format(TIME));
    }

    /** Writes a temp file, copies the old file to .bak, then moves the new file in place. */
    private void write(Path target, List<String> columns, List<String> rows) {
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        Path backup = target.resolveSibling(target.getFileName() + ".bak");

        try {
            Files.createDirectories(target.getParent());

            try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                writer.write(CsvUtil.formatLine(columns));
                writer.newLine();
                for (String row : rows) {
                    writer.write(row);
                    writer.newLine();
                }
            }

            if (Files.exists(target)) {
                Files.copy(target, backup, StandardCopyOption.REPLACE_EXISTING);
            }
            try {
                Files.move(temp, target,
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException notAtomic) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException cause) {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException ignored) {
                // The save already failed. The temp file can be deleted by hand.
            }
            throw DataAccessException.saveFailed(target, cause);
        }
    }

    // ------------------------------------------------------------------ loading

    private int loadSubjects() {
        CsvFile file = read(paths.subjectsFile(), SUBJECT_COLUMNS);
        int skipped = file.skipped;
        for (Map<String, String> row : file.rows) {
            try {
                data.addSubject(new Subject(text(row, "code"), text(row, "name")));
            } catch (RuntimeException broken) {
                skipped++;
            }
        }
        return skipped;
    }

    private int loadUsers() {
        CsvFile file = read(paths.usersFile(), USER_COLUMNS);
        int skipped = file.skipped;
        for (Map<String, String> row : file.rows) {
            try {
                User user = toUser(row);
                if (data.findByUsername(user.getUsername()) != null) {
                    skipped++;
                    continue;
                }
                data.addUser(user);
            } catch (RuntimeException broken) {
                skipped++;
            }
        }
        return skipped;
    }

    private static User toUser(Map<String, String> row) {
        UserRole role = UserRole.valueOf(text(row, "role").trim().toUpperCase());
        String id = text(row, "id");
        String fullName = text(row, "fullName");
        String username = text(row, "username");
        String email = text(row, "email");
        String salt = text(row, "salt");
        String hash = text(row, "hash");
        boolean active = parseActive(text(row, "active"));
        LocalDate createdAt = LocalDate.parse(text(row, "createdAt"));

        switch (role) {
            case STUDENT:
                return new Student(id, fullName, username, email, salt, hash, active,
                        createdAt, text(row, "program"),
                        Integer.parseInt(text(row, "yearOfStudy")),
                        splitSet(text(row, "teachSubjects")),
                        splitSet(text(row, "learnSubjects")));
            case PEER_MENTOR:
                return new PeerMentor(id, fullName, username, email, salt, hash,
                        active, createdAt, splitSet(text(row, "mentorSubjects")), null);
            case ADMINISTRATOR:
                return new Administrator(id, fullName, username, email, salt, hash,
                        active, createdAt, text(row, "staffTitle"));
            default:
                throw new IllegalArgumentException("Unknown role " + role);
        }
    }

    private int loadSpaces() {
        CsvFile file = read(paths.spacesFile(), LEGACY_SPACE_COLUMNS);
        int skipped = file.skipped;
        for (Map<String, String> row : file.rows) {
            try {
                data.addSpace(new StudySpace(
                        text(row, "id"),
                        text(row, "name"),
                        text(row, "location"),
                        Integer.parseInt(text(row, "capacity")),
                        SpaceType.valueOf(text(row, "type").trim().toUpperCase()),
                        parseActive(text(row, "active")),
                        null, spaceFeatures(row)));
            } catch (RuntimeException broken) {
                skipped++;
            }
        }
        return skipped;
    }

    private static SpaceFeatures spaceFeatures(Map<String, String> row) {
        EnumSet<Amenity> amenities = EnumSet.noneOf(Amenity.class);
        for (String value : splitSet(text(row, "amenities"))) {
            amenities.add(Amenity.valueOf(value));
        }
        String noise = text(row, "noiseLevel").strip();
        return new SpaceFeatures(amenities,
                noise.isEmpty() ? NoiseLevel.UNKNOWN : NoiseLevel.valueOf(noise),
                text(row, "conditionNote"));
    }

    private int loadAvailability() {
        CsvFile file = read(paths.availabilityFile(), SLOT_COLUMNS);
        int skipped = file.skipped;
        for (Map<String, String> row : file.rows) {
            try {
                AvailabilitySlot slot = new AvailabilitySlot(
                        text(row, "slotId"),
                        text(row, "ownerType").trim().toUpperCase(),
                        text(row, "ownerId"),
                        DayOfWeek.valueOf(text(row, "dayOfWeek").trim().toUpperCase()),
                        LocalTime.parse(text(row, "startTime"), TIME),
                        LocalTime.parse(text(row, "endTime"), TIME));
                if (!attach(slot)) {
                    skipped++;
                }
            } catch (RuntimeException broken) {
                skipped++;
            }
        }
        return skipped;
    }

    private boolean attach(AvailabilitySlot slot) {
        if (AvailabilitySlot.OWNER_USER.equals(slot.getOwnerType())) {
            for (User user : data.getUsers()) {
                if (user.getId().equals(slot.getOwnerId()) && user instanceof PeerMentor) {
                    PeerMentor mentor = (PeerMentor) user;
                    if (mentor.getAvailability().contains(slot)) {
                        return false;
                    }
                    mentor.addAvailability(slot);
                    return true;
                }
            }
            return false;
        }

        for (StudySpace space : data.getSpaces()) {
            if (space.getId().equals(slot.getOwnerId())) {
                if (space.getSlots().contains(slot)) {
                    return false;
                }
                space.addSlot(slot);
                return true;
            }
        }
        return false;
    }

    private int loadRequests() {
        CsvFile file = read(paths.requestsFile(), REQUEST_COLUMNS);
        int skipped = file.skipped;
        for (Map<String, String> row : file.rows) {
            try {
                String respondedAt = text(row, "respondedAt");
                data.addRequest(new TutoringRequest(
                        text(row, "id"),
                        text(row, "studentId"),
                        text(row, "targetId"),
                        text(row, "subjectCode"),
                        text(row, "message"),
                        RequestStatus.valueOf(text(row, "status").trim().toUpperCase()),
                        LocalDate.parse(text(row, "createdAt")),
                        respondedAt.isBlank() ? null : LocalDate.parse(respondedAt)));
            } catch (RuntimeException broken) {
                skipped++;
            }
        }
        return skipped;
    }

    private int loadReservations() {
        CsvFile file = read(paths.reservationsFile(), RESERVATION_COLUMNS);
        int skipped = file.skipped;
        for (Map<String, String> row : file.rows) {
            try {
                data.addReservation(new Reservation(
                        text(row, "id"),
                        text(row, "requestId"),
                        text(row, "spaceId"),
                        text(row, "reservedById"),
                        LocalDate.parse(text(row, "date")),
                        LocalTime.parse(text(row, "startTime"), TIME),
                        LocalTime.parse(text(row, "endTime"), TIME),
                        ReservationStatus.valueOf(text(row, "status").trim().toUpperCase()),
                        LocalDate.parse(text(row, "createdAt"))));
            } catch (RuntimeException broken) {
                skipped++;
            }
        }
        return skipped;
    }

    /** Reads one file. A missing file gives no rows. Bad rows are skipped and counted. */
    private CsvFile read(Path file, List<String> expectedColumns) {
        if (Files.notExists(file)) {
            return new CsvFile(Arrays.asList(), 0);
        }

        List<Map<String, String>> rows = new ArrayList<>();
        int skipped = 0;

        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line = reader.readLine();
            List<String> names = expectedColumns;

            if (line != null) {
                line = line.startsWith("\uFEFF") ? line.substring(1) : line;
                List<String> firstCells = CsvUtil.parseLine(line);
                if (!firstCells.isEmpty()
                        && firstCells.get(0).trim().equalsIgnoreCase(expectedColumns.get(0))) {
                    names = firstCells;
                    line = reader.readLine();
                }
            }

            while (line != null) {
                List<String> cells = CsvUtil.parseLine(line);
                boolean blank = cells.size() == 1 && cells.get(0).isBlank();
                if (blank || cells.size() != names.size()) {
                    skipped++;
                } else {
                    Map<String, String> row = new LinkedHashMap<>();
                    for (int i = 0; i < names.size(); i++) {
                        row.put(names.get(i), cells.get(i));
                    }
                    rows.add(row);
                }
                line = reader.readLine();
            }
        } catch (IOException cause) {
            throw DataAccessException.loadFailed(file, cause);
        }

        return new CsvFile(rows, skipped);
    }

    private void observeIds() {
        for (User user : data.getUsers()) {
            observeId(user.getId());
            if (user instanceof PeerMentor) {
                PeerMentor mentor = (PeerMentor) user;
                for (AvailabilitySlot slot : mentor.getAvailability()) {
                    observeId(slot.getId());
                }
            }
        }
        for (StudySpace space : data.getSpaces()) {
            observeId(space.getId());
            for (AvailabilitySlot slot : space.getSlots()) {
                observeId(slot.getId());
            }
        }
        for (TutoringRequest request : data.getRequests()) {
            observeId(request.getId());
        }
        for (Reservation reservation : data.getReservations()) {
            observeId(reservation.getId());
        }
    }

    private void observeId(String id) {
        int dash = id.lastIndexOf('-');
        if (dash <= 0 || dash == id.length() - 1) {
            return;
        }
        try {
            data.observeId(id.substring(0, dash), Integer.parseInt(id.substring(dash + 1)));
        } catch (NumberFormatException notAnId) {
            // Not a generated id, so there is no counter to update.
        }
    }

    private static String text(Map<String, String> row, String column) {
        String value = row.get(column);
        return value == null ? "" : value;
    }

    private static boolean parseActive(String value) {
        if ("true".equalsIgnoreCase(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value)) {
            return false;
        }
        throw new IllegalArgumentException("active must be true or false, was " + value);
    }

    private static List<String> splitSet(String field) {
        List<String> values = new ArrayList<>();
        for (String part : field.split("\\|")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                values.add(trimmed);
            }
        }
        return values;
    }

    /** The good rows of one file, plus the number of skipped rows. */
    private static final class CsvFile {

        private final List<Map<String, String>> rows;
        private final int skipped;

        private CsvFile(List<Map<String, String>> rows, int skipped) {
            this.rows = rows;
            this.skipped = skipped;
        }
    }
}
