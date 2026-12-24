# Console model field reference

These notes cover the oopproject console classes. See [Desktop design](docs/Design.md) for the JavaFX application.

> Visibility legend: `-` = private, `#` = protected, `~` = package-private.
> "Final" means the field is assigned once in the constructor and never
> changed (encapsulation by immutability).

---

## 1. Constant-Holder Classes (`oopproject.constants`)

These final, non-instantiable classes hold `public static final String`
constants and replace what would otherwise be enum types. The project
contains **no `enum` declarations anywhere**; every role, request
status, day, and space type is a stable String constant.

### RoleConstants
| Field | Type | Notes |
|---|---|---|
| `STUDENT` | String ("STUDENT") | student role |
| `PEER_MENTOR` | String ("PEER_MENTOR") | peer mentor role |
| `ADMINISTRATOR` | String ("ADMINISTRATOR") | SIT administrator role |

### RequestStatusConstants
| Field | Type | Notes |
|---|---|---|
| `PENDING` | String | request created, awaiting decision |
| `ACCEPTED` | String | receiver accepted |
| `REJECTED` | String | receiver declined |
| `CANCELLED` | String | sender withdrew |

### DayOfWeekConstants
| Field | Type | Notes |
|---|---|---|
| `MONDAY … SUNDAY` | String | 7 canonical day names |
| `ALL_DAYS` | List&lt;String&gt; | ordered, unmodifiable Monday-first list |

### SpaceTypeConstants
| Field | Type | Notes |
|---|---|---|
| `CLASSROOM` | String | formal teaching room |
| `HUDDLE_STUDY` | String | small huddle / study pod |

---

## 2. Custom Exceptions (`oopproject.exceptions`)

All four extend `java.lang.Exception` (checked) and carry a
`private static final long serialVersionUID = 1L;`.

### DoubleBookingException
| Visibility | Field | Type | Purpose |
|---|---|---|---|
| `-` | `spaceId` | String | id of the already-booked space |
| `-` | `conflictDescription` | String | human-readable slot info |

### InvalidLoginException
| Visibility | Field | Type | Purpose |
|---|---|---|---|
| `-` | `attemptedUsername` | String | username typed (for logging) |
| `-` | `reason` | String | `MISSING_USER` / `BAD_PASSWORD` / `DISABLED` |

### SpaceFullException
| Visibility | Field | Type | Purpose |
|---|---|---|---|
| `-` | `spaceId` | String | id of the full space |
| `-` | `capacity` | int | declared capacity |
| `-` | `currentOccupancy` | int | how many are already in |

### InvalidInputException
| Visibility | Field | Type | Purpose |
|---|---|---|---|
| `-` | `fieldName` | String | which field was bad |
| `-` | `rejectedValue` | String | the offending value |

---

## 3. Interfaces (`oopproject.interfaces`)

### Reservable (contract for bookable resources)
No instance variables. Declares methods: `getReservableId`,
`getReservableName`, `getCapacity`, `isAvailable`, `reserve`,
`cancelReservation`, `getReservations`, `addAvailability`,
`removeAvailability`.

### Matchable (contract for users that can be matched)
No instance variables. Declares methods: `getSubjectsCanTeach`,
`getSubjectsNeedHelp`, `sharedTeachableSubjects`, `matchScore`,
`matches`.

---

## 4. Model Classes (`oopproject.models`)

All implement `Serializable` and carry
`private static final long serialVersionUID = 1L;`.

### Subject  (immutable)
| Visibility | Field | Type | Purpose |
|---|---|---|---|
| `-` final | `code` | String | unique key, e.g. "SIT-102" |
| `-` final | `name` | String | display name |
| `-` final | `department` | String | owning department |
| `-` final | `creditHours` | int | credit hours |
| `-` final | `description` | String | free text |

### TimeSlot  (immutable)
| Visibility | Field | Type | Purpose |
|---|---|---|---|
| `-` final | `day` | String | weekday (a DayOfWeekConstants value) |
| `-` final | `startTime` | LocalTime | inclusive start |
| `-` final | `endTime` | LocalTime | exclusive end |
| `-` final | `label` | String | optional label |

### StudySpace  (implements Reservable)
| Visibility | Field | Type | Purpose |
|---|---|---|---|
| `-` final | `spaceId` | String | unique id |
| `-` | `name` | String | display name |
| `-` | `location` | String | building/floor/room |
| `-` final | `type` | String | CLASSROOM / HUDDLE_STUDY (SpaceTypeConstants) |
| `-` | `capacity` | int | max occupants |
| `-` | `active` | boolean | admin disable flag |
| `-` final | `availability` | Map&lt;DayOfWeek, List&lt;TimeSlot&gt;&gt; | weekly schedule |
| `-` final | `reservations` | List&lt;Reservation&gt; | all reservations on this space |

### StudyRequest
| Visibility | Field | Type | Purpose |
|---|---|---|---|
| `-` final | `requestId` | String | unique id |
| `-` final | `senderId` | String | who asked |
| `-` final | `receiverId` | String | who is asked |
| `-` final | `subject` | Subject | topic |
| `-` final | `assignmentRef` | String | coursework ref |
| `-` final | `createdDate` | LocalDate | creation date |
| `-` | `requestedDate` | LocalDate | optional target date |
| `-` | `message` | String | free text |
| `-` | `status` | String | lifecycle state (RequestStatusConstants) |
| `-` | `decidedDate` | LocalDate | accept/reject date |
| `-` | `reservationId` | String | linked reservation |
| `-` | `rejectReason` | String | reason if rejected |

### Reservation
| Visibility | Field | Type | Purpose |
|---|---|---|---|
| `-` final | `reservationId` | String | unique id |
| `-` final | `spaceId` | String | reserved space |
| `-` final | `date` | LocalDate | calendar date |
| `-` final | `timeSlot` | TimeSlot | weekly window |
| `-` final | `participantIds` | List&lt;String&gt; | user ids in the group |
| `-` | `reservedById` | String | booker |
| `-` | `assignmentRef` | String | subject/assignment tag |
| `-` | `note` | String | free text |
| `-` | `active` | boolean | soft-delete flag |
| `-` final | `createdAt` | long | epoch millis |

---

## 5. Core User Hierarchy (`oopproject.core`)

### User  (abstract base)
| Visibility | Field | Type | Purpose |
|---|---|---|---|
| `#` | `id` | String | SIT student/staff id |
| `#` | `username` | String | login handle (unique) |
| `#` | `password` | String | credentials |
| `#` | `fullName` | String | display name |
| `#` | `email` | String | contact email |
| `#` | `phone` | String | contact phone |
| `#` | `department` | String | programme / dept |
| `#` | `yearOrGrade` | String | year or staff grade |
| `#` | `role` | String | role discriminator (RoleConstants) |
| `#` | `dateRegistered` | LocalDate | account creation date |
| `#` | `lastLogin` | LocalDate | last successful login |
| `#` | `active` | boolean | account enabled flag |
| `#` | `profilePicturePath` | String | avatar path |
| `#` | `bio` | String | short bio |

Abstract methods (no field): `describeRole()`, `toCsvRow()`.

### Student  (extends User, implements Matchable)
| Visibility | Field | Type | Purpose |
|---|---|---|---|
| `-` final | `subjectsCanTeach` | Set&lt;Subject&gt; | can help others with |
| `-` final | `subjectsNeedHelp` | Set&lt;Subject&gt; | wants help with |
| `-` final | `sentRequests` | List&lt;StudyRequest&gt; | outgoing requests |
| `-` final | `receivedRequests` | List&lt;StudyRequest&gt; | incoming requests |
| `-` final | `reservations` | List&lt;Reservation&gt; | own reservations |
| `-` final | `studyPartnerIds` | List&lt;String&gt; | partnership history |
| `-` | `gpa` | String | optional GPA |
| `-` | `cohort` | String | intake label |

### PeerMentor  (extends User, implements Matchable)
| Visibility | Field | Type | Purpose |
|---|---|---|---|
| `-` final | `subjectsCanMentor` | Set&lt;Subject&gt; | subjects mentored |
| `-` final | `availableTimeSlots` | List&lt;TimeSlot&gt; | weekly availability |
| `-` final | `mentoringRequests` | List&lt;StudyRequest&gt; | received requests |
| `-` final | `upcomingSessions` | List&lt;StudyRequest&gt; | accepted sessions |
| `-` final | `assignedSpaceIds` | List&lt;String&gt; | assigned spaces |
| `-` | `maxConcurrentMentees` | int | concurrency cap |
| `-` | `approved` | boolean | admin approval flag |

### Administrator  (extends User)
| Visibility | Field | Type | Purpose |
|---|---|---|---|
| `-` final | `managedSpaceIds` | List&lt;String&gt; | spaces managed |
| `-` final | `approvedMentorIds` | List&lt;String&gt; | mentors approved |
| `-` final | `disabledUserIds` | List&lt;String&gt; | users disabled |
| `-` | `staffTitle` | String | job title |
| `-` | `officeLocation` | String | office |
| `-` | `spaceQuota` | int | max spaces registerable |

---

## 6. Data Layer (`oopproject.data`)

### DataManager  (singleton, Serializable)
| Visibility | Field | Type | Purpose |
|---|---|---|---|
| `-` static volatile | `instance` | DataManager | the singleton |
| `-` final | `users` | Map&lt;String, User&gt; | username -> user |
| `-` final | `subjects` | Map&lt;String, Subject&gt; | code -> subject |
| `-` final | `studySpaces` | Map&lt;String, StudySpace&gt; | id -> space |
| `-` final | `requests` | List&lt;StudyRequest&gt; | every request |
| `-` final | `reservations` | List&lt;Reservation&gt; | every reservation |
| `-` | `requestCounter` | int | auto-increment for request ids |
| `-` | `dataDirectory` | String | where files are saved |

---
