# Design and verification

## Desktop architecture

The JavaFX entry point is edu.sit.tutoring.Launcher. MainApp acquires a store lock and loads CSV records. SceneNavigator injects the active session into each controller and protects role-specific routes. FXML describes each view and css/main.css defines the shared styles.

| OOP concept | Implementation | Observable effect |
|---|---|---|
| Abstraction and inheritance | Student, PeerMentor and Administrator extend the abstract User class. | Each role shares identity and credentials and holds its own profile details. |
| Polymorphism | Each subclass implements roleLabel(). | The same dashboard and user table can display distinct role names. |
| Encapsulation | TutoringRequest controls response and cancellation methods. | An already answered request cannot be answered again. |
| Composition | TutoringService takes a DataManager and works with its AppData store. | A test can use an isolated temporary store. |
| Interfaces and generics | Matchable.sharedSubjects and RoomAssignment.bestFit are shared with the console model. | The desktop reuses subject matching and room ranking. |

## Booking decisions

The service ranks active matches by shared learning subjects and then username. An active student involved in an accepted request may reserve a room. Suggestions cover today and the next 13 calendar days in local time. Candidate hours start at half-hour intervals from the room opening time, at mentor start times, or when another booking ends. Manual entry supports other durations and start times.

The same availability checks apply to suggestions, manual searches and final bookings. Mentor hours must cover the entire session. Student peers have no published schedule, so their existing reservations are checked. The room must be active, seat at least two people and be free for the full interval. Back-to-back bookings are allowed. Rooms sort by capacity and then ID. Choosing a suggestion only fills the form. Saving a booking checks availability again.

## Verification

Run the Windows launcher with the test argument. Maven writes detailed reports under target/surefire-reports/. The suite includes the following checks.

| Test | Coverage |
|---|---|
| DataPathsTest and DataManagerRoundTripTest | Sample catalog, existing files, CSV reload and ID continuity |
| AuthServiceTest and PasswordUtilTest | Registration, login and password handling |
| AdminServiceTest | Subject changes and last-administrator protection |
| ProfileServiceTest and MentorServiceTest | Teaching, learning and weekly availability |
| StudySpaceServiceTest | Space changes, time overlaps and bulk weekdays |
| TutoringWorkflowTest | Ownership, duplicate requests, restart, rollback, off-grid mentor hours, stale slots and cancellation |
| SessionContextTest and SidebarTest | Session state and available routes |

The separate oopproject.Main demonstration retains the original console domain model. Its serialized data format is separate from the JavaFX CSV store. The desktop classes are under src/main/java/edu/sit/tutoring and tests under src/test/java/edu/sit/tutoring.
