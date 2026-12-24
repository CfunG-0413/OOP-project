package oopproject;

import oopproject.core.Administrator;
import oopproject.core.PeerMentor;
import oopproject.core.Student;
import oopproject.core.User;
import oopproject.data.DataManager;
import oopproject.constants.DayOfWeekConstants;
import oopproject.constants.SpaceTypeConstants;
import oopproject.exceptions.DoubleBookingException;
import oopproject.exceptions.InvalidInputException;
import oopproject.exceptions.InvalidLoginException;
import oopproject.exceptions.SpaceFullException;
import oopproject.interfaces.Matchable;
import oopproject.models.Reservation;
import oopproject.models.StudyRequest;
import oopproject.models.StudySpace;
import oopproject.models.Subject;
import oopproject.models.TimeSlot;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

/**
 * Console demo driver for the SIT Student Peer Tutoring and Study
 * Collaboration System.
 *
 * Walks through every capability described in the proposal so the team
 * can verify the OOP plumbing (inheritance, polymorphism, encapsulation,
 * interfaces, enums, custom exceptions, singleton DataManager,
 * serializable persistence) end to end.
 *
 * Run with:
 *   java -cp build oopproject.Main
 */
public class Main {

    public static void main(String[] args) {
        DataManager.resetForTesting();
        DataManager dm = DataManager.getInstance();
        dm.setDataDirectory("data");

        header("SIT PEER TUTORING & STUDY COLLABORATION SYSTEM - DEMO");

        // 1. Subject catalogue
        Subject oop   = new Subject("SIT-102", "Object-Oriented Programming",
                "Software Engineering", 4, "Java OOP fundamentals");
        Subject ds    = new Subject("SIT-201", "Data Structures",
                "Software Engineering", 4, "Lists, trees, graphs");
        Subject calc  = new Subject("MATH-201", "Calculus II",
                "Mathematics", 3, "Integration and series");
        dm.registerSubject(oop);
        dm.registerSubject(ds);
        dm.registerSubject(calc);

        // 2. Users: one administrator, two students, one peer mentor
        String demoPassword = java.util.UUID.randomUUID().toString();
        Administrator admin = new Administrator("SIT-AD-001", "admin", demoPassword, "Selam Admin");
        Student maya   = new Student("DEMO-ST-01", "maya",   demoPassword, "Maya Demo");
        Student alex  = new Student("DEMO-ST-02", "alex",  demoPassword, "Alex Demo");
        PeerMentor dani = new PeerMentor("DEMO-ST-03", "dani", demoPassword, "Dani Demo");

        // student subject preferences
        maya.addSubjectNeedHelp(oop);     maya.addSubjectCanTeach(calc);
        alex.addSubjectNeedHelp(calc);   alex.addSubjectCanTeach(oop);
        alex.addSubjectNeedHelp(oop);
        dani.addSubjectCanMentor(oop);
        dani.addSubjectCanMentor(ds);
        dani.addAvailableTimeSlot(new TimeSlot(DayOfWeekConstants.MONDAY, "14:00", "16:00"));
        dani.addAvailableTimeSlot(new TimeSlot(DayOfWeekConstants.WEDNESDAY, "10:00", "12:00"));

        try {
            dm.registerUser(admin);
            dm.registerUser(maya);
            dm.registerUser(alex);
            dm.registerUser(dani);
        } catch (InvalidInputException e) {
            System.err.println("Registration failed: " + e.getMessage());
        }
        admin.approveMentor(dani.getId());
        System.out.println("Registered users:");
        dm.getAllUsers().forEach(u -> System.out.println("  " + u));

        // 3. Study spaces registered by the administrator
        StudySpace huddleA = new StudySpace("SPACE-001", "Library Huddle Pod A",
                "Library, 2F", SpaceTypeConstants.HUDDLE_STUDY, 4);
        huddleA.addAvailability(DayOfWeekConstants.MONDAY,
                new TimeSlot(DayOfWeekConstants.MONDAY, "14:00", "16:00"));
        huddleA.addAvailability(DayOfWeekConstants.WEDNESDAY,
                new TimeSlot(DayOfWeekConstants.WEDNESDAY, "10:00", "12:00"));
        StudySpace lab1 = new StudySpace("SPACE-002", "Block C Lab 1",
                "Block C, 1F", SpaceTypeConstants.CLASSROOM, 30);
        lab1.addAvailability(DayOfWeekConstants.MONDAY,
                new TimeSlot(DayOfWeekConstants.MONDAY, "14:00", "16:00"));
        dm.registerSpace(huddleA);
        dm.registerSpace(lab1);
        admin.registerSpace(huddleA);
        admin.registerSpace(lab1);
        System.out.println("\nRegistered spaces:");
        dm.getAllSpaces().forEach(s -> System.out.println("  " + s));

        // 4. Login demo (success + failure)
        header("LOGIN DEMO");
        try {
            User u = dm.login("maya", demoPassword);
            System.out.println("Login OK: " + u.describeRole());
        } catch (InvalidLoginException e) {
            System.out.println("Login failed: " + e.getMessage());
        }
        try {
            dm.login("maya", "wrong");
        } catch (InvalidLoginException e) {
            System.out.println("Expected failure: " + e.getReason() + " - " + e.getMessage());
        }

        // 5. Matching demo: who can teach OOP to Alex?
        header("MATCHING DEMO (Alex needs OOP)");
        List<Matchable> matches = dm.findMatchesFor(alex);
        matches.forEach(m -> System.out.println("  " + ((User) m).getFullName()
                + " (" + ((User) m).getRole() + ") score="
                + m.matchScore(alex)));

        // 6. Study request lifecycle
        header("STUDY REQUEST LIFECYCLE");
        try {
            StudyRequest req = dm.createRequest(alex.getId(), dani.getId(),
                    oop, "Assignment-3", "Please help with polymorphism");
            System.out.println("Created: " + req);
            System.out.println("Status now: " + req.getStatus());
            dm.acceptRequest(req.getRequestId());
            System.out.println("After accept: " + req.getStatus());
            System.out.println("Dani upcoming sessions: "
                    + dani.getUpcomingSessions().size());
        } catch (InvalidInputException e) {
            System.err.println("Request failed: " + e.getMessage());
        }

        // 7. Reservation + double-booking guard
        header("RESERVATION DEMO");
        TimeSlot monSlot = new TimeSlot(DayOfWeekConstants.MONDAY, "14:00", "16:00");
        try {
            Reservation r1 = dm.reserveSpace("SPACE-001", LocalDate.now().with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.MONDAY)),
                    monSlot, Arrays.asList(alex.getId(), dani.getId()), alex.getId());
            System.out.println("Reserved: " + r1);
        } catch (DoubleBookingException | SpaceFullException e) {
            System.out.println("Reserve failed: " + e.getMessage());
        }
        // try the same slot again -> should be blocked
        try {
            dm.reserveSpace("SPACE-001", LocalDate.now().with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.MONDAY)),
                    monSlot, Arrays.asList(maya.getId()), maya.getId());
        } catch (DoubleBookingException e) {
            System.out.println("Double-booking correctly blocked: " + e.getMessage());
        } catch (SpaceFullException e) {
            System.out.println("Capacity correctly blocked: " + e.getMessage());
        }

        // 8. Assignment engine
        header("AUTO-ASSIGN PEERS TO SPACE");
        try {
            Reservation assigned = dm.assignPeersToSpace(ds, "Assignment-2",
                    LocalDate.now().with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.WEDNESDAY)),
                    new TimeSlot(DayOfWeekConstants.WEDNESDAY, "10:00", "12:00"),
                    Arrays.asList(maya.getId(), alex.getId()));
            System.out.println("Assigned: " + assigned);
        } catch (DoubleBookingException | SpaceFullException e) {
            System.out.println("Assignment failed: " + e.getMessage());
        }

        // 9. Persistence demo
        header("PERSISTENCE DEMO");
        try {
            dm.saveAll();
            System.out.println("Saved store to data/system.dat (" + dm.reservationCount()
                    + " reservations, " + dm.requestCount() + " requests)");
            DataManager.resetForTesting();
            boolean loaded = DataManager.getInstance().loadAll();
            System.out.println("Reloaded: " + loaded + " -> " + DataManager.getInstance());
        } catch (Exception e) {
            System.err.println("Persistence failed: " + e.getMessage());
        }

        // 10. Admin dashboard summary
        header("ADMIN DASHBOARD SUMMARY");
        DataManager fresh = DataManager.getInstance();
        System.out.println("Students:     " + fresh.studentCount());
        System.out.println("Peer mentors: " + fresh.mentorCount());
        System.out.println("Admins:       " + fresh.adminCount());
        System.out.println("Study spaces: " + fresh.spaceCount());
        System.out.println("Requests:     " + fresh.requestCount());
        System.out.println("Reservations: " + fresh.reservationCount());

        System.out.println("\nDone. All OOP concepts exercised: encapsulation, "
                + "inheritance, polymorphism, interfaces, constant-holder classes "
                + "(role/status/day/space-type), custom exceptions, singleton "
                + "DataManager, and serializable file persistence.");
    }

    private static void header(String text) {
        System.out.println("\n=== " + text + " ===");
    }
}
