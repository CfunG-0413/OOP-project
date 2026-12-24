# SIT Peer Tutoring and Study Space Management

**Object-Oriented Programming · Section B · Group 5**
Java 21+ · JavaFX 21 · FXML · Maven Wrapper · JUnit 5

Students find classmates or mentors who teach a subject they need. After accepting a request, the pair can share a room booking. The dashboard shows incoming requests, accepted requests and the next session.

![Student dashboard with a scheduled tutoring session](docs/student.png)

> Integration status: These instructions describe the complete application. The desktop requires the data, services, controllers and FXML from the other Group 5 branches. Run the full checks after combining them.

## Run on Windows

1. Install a JDK 21 or newer. Check that **java -version** and **javac -version** both work, or set JAVA_HOME to the JDK folder.
2. Extract the whole ZIP to a writable folder. Keep the hidden .mvn directory.
3. Double-click **Start-Tutoring.cmd**. The first build downloads Maven and JavaFX. Internet access is needed until the dependencies are cached.
4. Select **Create an account**. This distribution has no saved logins. Use a separate username for each demonstration role.

Run from PowerShell in the folder containing pom.xml:

| Task | Command |
|---|---|
| Start JavaFX | ` .\Start-Tutoring.cmd ` |
| Run automated tests | ` .\Start-Tutoring.cmd test ` |
| Create a local administrator while the app is closed | ` .\Start-Tutoring.cmd setup-admin ` |
| Run the separate console demonstration | ` .\Start-Tutoring.cmd demo ` |

On macOS or Linux, give the launchers execute permission with `chmod +x mvnw build_and_run.sh`, then use `./build_and_run.sh` or `./build_and_run.sh test`. The JavaFX desktop needs a graphical session. To work in an IDE, open pom.xml and run the Maven javafx:run goal.

## Reproduce a complete session

1. Register a **peer mentor**. In Profile, add **SIT-102** and Monday hours **14:00–16:00**. Log out.
2. Register a **student**. In Profile, add SIT-102 under subjects to learn. Open Tutoring and find the mentor by name or course code. Send a short request.
3. Sign in as the mentor. Filter requests by **Needs my reply**, select the request and accept it.
4. Sign in as the student. In Reservations select the accepted request, then a suggested Monday hour. Review the room and click **Book selected room**. The four-seat Library Huddle Pod A is preferred over the 30-seat lab when both are free.
5. Open Dashboard as each participant to see the session. Try an overlapping time to check conflict detection. The booking owner can cancel a future session. The history retains cancelled sessions.
6. Close the application and run **setup-admin** in a terminal. Sign in as that administrator to manage room hours, search accounts, edit subjects and inspect reservations.

![Suggested one-hour slot and room selection](docs/booking.png)

[Tutor search](docs/matches.png) · [Design and verification](docs/Design.md)

## Storage and scope

The desktop application is a single-computer teaching project. Roles share one store and take turns signing in. The first desktop launch copies the sample catalog from src/main/resources/catalog into data/. It contains three subjects, two spaces and their weekly hours. Existing catalog files take precedence. For a clean demo use a new extracted folder.

Keep data/ private. It contains account details, salted password hashes, schedules and CSV backups. Anyone with local filesystem access can read or modify those files. Use demonstration identities. The separate console demo uses temporary credentials and writes serialized example data under target/demo/. Its store is independent of the JavaFX application.

## Repository contents

Commit the source files, docs, wrappers, .mvn, .gitignore, .gitattributes and pom.xml. The runtime data, build output and IDE settings are ignored. The sample catalog is versioned separately, so a clean clone starts with the same rooms and subjects.

Dependencies: [OpenJFX](https://openjfx.io/), [Apache Maven Wrapper](https://maven.apache.org/wrapper/) and [JUnit](https://junit.org/junit5/).
