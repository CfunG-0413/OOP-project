# Student Peer Tutoring and Study Collaboration System

Desktop application for SIT, Group 6, Section B.  
Java 25 · JavaFX (FXML + CSS) · Maven · CSV persistence.

## Features

- User registration and login with PBKDF2 password hashing
- Student and peer mentor profiles with subject selection
- Availability slots with overlap checks
- Tutoring requests: find a match, send, accept, reject or cancel
- Study space reservations with double-booking checks
- Study space management and bulk weekday slot creation
- Study materials listed for every space so students see what a room offers
- Role dashboards for student, peer mentor and administrator
- Switch account button on every screen
- CSV-based persistence with atomic writes
- Reusable JavaFX components and a shared stylesheet

## Requirements

- JDK 25
- No global Maven install is required; the wrapper is committed

## Build and run

```bash
./mvnw -q compile      # compile
./mvnw test            # run the JUnit 5 tests
./mvnw javafx:run      # launch the application
```

On Windows `cmd`, use `mvnw.cmd` instead of `./mvnw`.

The first `./mvnw` run downloads Maven 3.9.9 into `~/.m2/wrapper`; the first build downloads JavaFX. Both are one-time and need a network connection.

## Project layout

```
src/main/java/edu/sit/tutoring/
├── Launcher.java          entry point
├── MainApp.java           JavaFX Application
├── model/                 data classes and enums
├── service/               business logic by feature area
├── data/                  paths, app data and CSV manager
├── util/                  validation, hashing, CSV parsing
└── ui/                    navigation, controllers, components, theme
src/main/resources/
├── fxml/                  screens by feature area
└── css/                   colour tokens and styles
data/                      runtime CSV files, created on first run
```

## Group package ownership

| Member | Package or project area | Responsibility |
| --- | --- | --- |
| Ofijan | `edu.sit.tutoring.data` | Application data, data paths, seed data and persistence manager |
| Sifen | `edu.sit.tutoring.ui` | JavaFX navigation, controllers, reusable components and theme |
| Samuel | `edu.sit.tutoring.util` | Shared validation, password, parsing and utility classes |
| Yossef | `src/main/resources` (FXML and CSS) | UI layouts and stylesheet resources |
| Minase | `edu.sit.tutoring.model`, `edu.sit.tutoring.service`, and application entry points | Domain models, business services, `Launcher.java` and `MainApp.java` |

## Testing

```bash
./mvnw test
```

## Demo accounts

When the data folder is empty, the app adds demo accounts. Password: `Password123!`

| Role | Username |
| --- | --- |
| Administrator | `chen` |
| Peer mentor | `bilal` |
| Student | `amina`, `zara` |

The app also adds the administrator `chen` when the data has no administrator account.

## Data storage

Runtime CSV files are created in `data/` on first run. They are excluded from version control.
