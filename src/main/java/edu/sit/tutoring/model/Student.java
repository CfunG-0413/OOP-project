package edu.sit.tutoring.model;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import edu.sit.tutoring.model.enums.UserRole;

/** Student account with subjects they can teach and subjects they need help with. */
public final class Student extends User {

    private final String program;
    private final int yearOfStudy;
    private final Set<String> teachSubjects = new LinkedHashSet<>();
    private final Set<String> learnSubjects = new LinkedHashSet<>();

    public Student(String id, String fullName, String username, String email,
                   String passwordSalt, String passwordHash, boolean active,
                   LocalDate createdAt, String program, int yearOfStudy,
                   Collection<String> teachSubjects, Collection<String> learnSubjects) {
        super(id, fullName, username, email, passwordSalt, passwordHash,
                UserRole.STUDENT, active, createdAt);
        this.program = ModelChecks.requireText(program, "program");
        this.yearOfStudy = ModelChecks.requirePositive(yearOfStudy, "yearOfStudy");
        addAll(this.teachSubjects, teachSubjects, "teachSubjects");
        addAll(this.learnSubjects, learnSubjects, "learnSubjects");
    }

    @Override
    public String roleLabel() {
        return "Student";
    }

    public String getProgram() {
        return program;
    }

    public int getYearOfStudy() {
        return yearOfStudy;
    }

    public Set<String> getTeachSubjects() {
        return Collections.unmodifiableSet(teachSubjects);
    }

    public Set<String> getLearnSubjects() {
        return Collections.unmodifiableSet(learnSubjects);
    }

    public void addTeachSubject(String subjectCode) {
        teachSubjects.add(ModelChecks.requireText(subjectCode, "subjectCode"));
    }

    public void removeTeachSubject(String subjectCode) {
        teachSubjects.remove(subjectCode);
    }

    public void addLearnSubject(String subjectCode) {
        learnSubjects.add(ModelChecks.requireText(subjectCode, "subjectCode"));
    }

    public void removeLearnSubject(String subjectCode) {
        learnSubjects.remove(subjectCode);
    }

    private static void addAll(Set<String> target, Collection<String> source, String field) {
        if (source == null) {
            return;
        }
        for (String code : source) {
            target.add(ModelChecks.requireText(code, field + " entry"));
        }
    }
}
