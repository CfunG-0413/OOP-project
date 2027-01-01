# Student Peer Tutoring and Study Collaboration System

Desktop application for SIT, Group 5, Section B.

## Features

- User registration and login.
- Student and peer mentor profiles with subject selection
- Availability slots with overlap checks
- Tutoring requests: find a match, send, accept, reject or cancel
- Study space reservations with double-booking checks
- Study space management and bulk weekday slot creation
- Admin-maintained room amenities (whiteboard, projector, outlets, Wi-Fi), noise level and condition notes
- Optional reservation filters requiring all chosen amenities and the selected noise level
- Role dashboards for student, peer mentor and administrator
- Switch account button on every screen
- CSV-based persistence with atomic writes
- Reusable JavaFX components and a shared stylesheet

## Requirements

- JDK 25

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

Runtime CSV files are created in `data/` on first run. Existing space records load with unspecified facilities and keep their availability and reservations. Administrators can confirm room details in the Spaces tab; the extended CSV format is saved automatically. No local data reset is required.
