package edu.sit.tutoring.data;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import edu.sit.tutoring.model.Administrator;
import edu.sit.tutoring.model.AvailabilitySlot;
import edu.sit.tutoring.model.PeerMentor;
import edu.sit.tutoring.model.Student;
import edu.sit.tutoring.model.StudySpace;
import edu.sit.tutoring.model.SpaceFeatures;
import edu.sit.tutoring.model.SpaceFeatures.Amenity;
import edu.sit.tutoring.model.SpaceFeatures.NoiseLevel;
import edu.sit.tutoring.model.Subject;
import edu.sit.tutoring.model.User;
import edu.sit.tutoring.model.enums.SpaceType;
import edu.sit.tutoring.model.enums.UserRole;
import edu.sit.tutoring.util.PasswordUtil;

/** Demo data used when the data folder is empty. */
public final class SeedData {

    public static final String DEMO_PASSWORD = "Password123!";

    private static final LocalDate JOINED = LocalDate.of(2026, 12, 1);

    private SeedData() {
    }

    public static void populate(AppData data) {
        data.addSubject(new Subject("CS102", "Databases"));
        data.addSubject(new Subject("MA201", "Discrete Mathematics"));
        data.addSubject(new Subject("IS310", "Systems Analysis"));

        data.addUser(administrator("U-0001", "Chen Wei", "chen", "Registrar"));

        String mentorSalt = PasswordUtil.newSaltBase64();
        data.addUser(new PeerMentor("U-0002", "Bilal Khan", "bilal", "bilal@student.sit.edu",
                mentorSalt, hash(mentorSalt), true, JOINED, Arrays.asList("CS102", "MA201"),
                Arrays.asList(mentorSlot("SL-0001", "U-0002", DayOfWeek.MONDAY, "10:00", "12:00"),
                        mentorSlot("SL-0002", "U-0002", DayOfWeek.TUESDAY, "14:00", "16:00"))));

        data.addUser(student("U-0003", "Amina Yusuf", "amina", "amina@student.sit.edu",
                "BSc Computing", 2, Arrays.asList("MA201"), Arrays.asList("CS102")));
        data.addUser(student("U-0004", "Zara Idris", "zara", "zara@student.sit.edu",
                "BSc Information Technology", 1, new ArrayList<>(), Arrays.asList("CS102")));

        data.addSpace(new StudySpace("SP-001", "Huddle 2", "Block A, level 3", 4,
                SpaceType.HUDDLE_SPACE, true,
                spaceSlots("SP-001", 11, DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
                        DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY),
                new SpaceFeatures(Set.of(Amenity.WHITEBOARD, Amenity.POWER_OUTLETS), NoiseLevel.QUIET,
                        "Demo: bring your own markers")));
        data.addSpace(new StudySpace("SP-002", "Lab 1", "Block B, level 1", 12,
                SpaceType.CLASSROOM, true,
                spaceSlots("SP-002", 16, DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                new SpaceFeatures(Set.of(Amenity.PROJECTOR, Amenity.WIFI, Amenity.POWER_OUTLETS),
                        NoiseLevel.MODERATE, "Demo: projector available")));
    }

    /** Adds the demo administrator when the data has no administrator. */
    public static boolean ensureAdministrator(AppData data) {
        for (User user : data.getUsers()) {
            if (user.getRole() == UserRole.ADMINISTRATOR) {
                return false;
            }
        }
        String username = "chen";
        int number = 1;
        while (data.findByUsername(username) != null) {
            username = "admin" + number++;
        }
        data.addUser(administrator(data.nextId(DataManager.ID_USER), "Chen Wei",
                username, "Registrar"));
        return true;
    }

    private static Administrator administrator(String id, String name, String username,
                                                String title) {
        String salt = PasswordUtil.newSaltBase64();
        return new Administrator(id, name, username, username + "@sit.edu.sg",
                salt, hash(salt), true, JOINED, title);
    }

    private static Student student(String id, String name, String username, String email,
                                   String program, int year,
                                   List<String> teach, List<String> learn) {
        String salt = PasswordUtil.newSaltBase64();
        return new Student(id, name, username, email, salt, hash(salt), true, JOINED,
                program, year, teach, learn);
    }

    private static AvailabilitySlot mentorSlot(String id, String ownerId, DayOfWeek day,
                                               String start, String end) {
        return new AvailabilitySlot(id, AvailabilitySlot.OWNER_USER, ownerId, day,
                LocalTime.parse(start), LocalTime.parse(end));
    }

    private static List<AvailabilitySlot> spaceSlots(String spaceId, int firstNumber,
                                                     DayOfWeek... days) {
        List<AvailabilitySlot> slots = new ArrayList<>();
        int number = firstNumber;
        for (DayOfWeek day : days) {
            slots.add(new AvailabilitySlot(String.format("SL-%04d", number++),
                    AvailabilitySlot.OWNER_SPACE, spaceId, day,
                    LocalTime.of(9, 0), LocalTime.of(17, 0)));
        }
        return slots;
    }

    private static String hash(String salt) {
        return PasswordUtil.hash(DEMO_PASSWORD.toCharArray(), salt);
    }
}
