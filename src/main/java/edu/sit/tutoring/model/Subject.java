package edu.sit.tutoring.model;

/** One subject in the catalogue, for example CS102 Databases. */
public final class Subject {

    private final String code;
    private final String name;

    public Subject(String code, String name) {
        this.code = ModelChecks.requireText(code, "code");
        this.name = ModelChecks.requireText(name, "name");
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return code + " — " + name;
    }
}
