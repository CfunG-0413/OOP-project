package edu.sit.tutoring;

/**
 * Entry point.
 *
 * <p>Launching through a class that does not extend {@code Application} keeps the app
 * runnable with a plain {@code java -jar} and without module-path flags, which is what
 * the non-modular project setup relies on.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        MainApp.main(args);
    }
}
