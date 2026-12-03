# CampusCue

**University Event Discovery & Smart Reminder System.** OOP mini project: a pure-Java Swing desktop app with CSV/TXT persistence.

> *Your campus. Your opportunities. Never miss a moment.*

Version 1.0. It implements all 16 features (F01–F16) of the project blueprint across a strict four-layer architecture:
**GUI → Service → Repository → File storage**. It uses only the Java standard library: no database, no Maven/Gradle and no external JARs.

---

## 1. Running it

### Prerequisites
A **JDK** (version 8 or newer). A JRE alone cannot compile. In IntelliJ you can use *File → Project Structure → SDK → Download JDK* (any vendor, 17 recommended).
The code is written Java 8-compatible, and the build targets Java 8 bytecode, so the JAR runs on any Java 8+ runtime.

### Windows (command line)
```
build.bat      :: compiles src/ and creates CampusCue.jar
run.bat        :: starts the app (builds first if needed)
test.bat       :: runs the automated test suite (33 tests)
```
If `javac` is not on your PATH, set `JAVA_HOME` to the JDK folder first.
macOS/Linux: `sh build.sh` then `java -jar CampusCue.jar`.

### IntelliJ IDEA / Eclipse
1. Open the project folder.
2. Mark `src` as **Sources Root** and `test` as **Test Sources Root**.
3. Run `campuscue.app.Main`. Run `campuscue.CampusCueTests` for the tests.

### Where data lives
Data is stored in the `data/` folder next to the classes/JAR (the project root when you use the scripts or the IDE). Backups go to `backups/`.
To use a different folder, pass `--data D:\somewhere\data`, `-Dcampuscue.data=...`, or set the `CAMPUSCUE_DATA` environment variable.
**Delete `data/` to reset to fresh demo data.**

### Demo accounts (created on first launch)
| Role | Email | Password |
|---|---|---|
| Administrator (Student Affairs Office) | admin@dubai.bits-pilani.ac.in | Admin@123 |
| Club rep: **any of the 29 clubs** (see list below) | `<club>@dubai.bits-pilani.ac.in`, for example acm@, treble@, groove@ | Club@1234 |
| Club rep (2nd Paribhasha rep, **inactive** until the admin activates it) | newrep@dubai.bits-pilani.ac.in | Club@1234 |
| Student | aisha@dubai.bits-pilani.ac.in | Student@123 |
| Student | rahul@dubai.bits-pilani.ac.in | Student@123 |

Change the admin password before the real demo using **Change password** in the sidebar (blueprint 13.1).

**Clubs of BITS Pilani Dubai Campus** (stored in `clubs.csv`; login prefix in brackets):
- **Student clubs:** Groove (groove), Treble (treble), Paribhasha (paribhasha), Shades (shades), Oh Crop (ohcrop), Reflections (reflections), Expressions (expressions), Flummoxed (flummoxed), Fashion Club (fashion), M.A.D. Club (mad), Supernova (supernova), Wall Street Club (wsc), Sports Club (sports), The Guild (guild)
- **Professional & technical associations:** ACM & ACM-W (acm), IEEE & WIE (ieee), AOEE (aoee), ASME (asme), SAE (sae), AIChE (aiche), Chimera (chimera), Skyline (skyline), IEI (iei), SWE (swe), GDGoC (gdgoc), MTC (mtc), CIIE (ciie), Team IFOR (ifor), MAHASAT (mahasat)

**Academic-year calendar.**
- The calendar contains **only real club events**, taken from the campus webmaster emails between 24 Aug and 2 Dec 2026 (64 entries from 18 clubs). The original dates are listed in [docs/webmaster-events-sem1-2026.md](docs/webmaster-events-sem1-2026.md).
- Because semester 1 is nearly over, the events are **mirrored into semester 2**: each one moves forward 22 weeks to the same weekday (for example, Thu 3 Sep becomes Thu 4 Feb, and 30 Nov becomes 3 May). They therefore all show as upcoming. Dates mentioned inside descriptions move with them.
- Where an email gave no clock time or room, the event uses a placeholder and its description says so.
- The 11 clubs that sent no emails (Treble, Paribhasha, M.A.D., Sports Club, The Guild, AOEE, SAE, AIChE, Skyline, CIIE, MAHASAT) have no calendar events.
- The academic year is the one containing today (from July onwards, the year starting now). Change `MIRROR_WEEKS` or the `CALENDAR` table in `DataSeeder.java` to adjust.

On top of the calendar, a few demo events are dated relative to "today", so the demo always works:
- Aisha has two **overlapping** workshops (ACM and GDGoC), which triggers the conflict warning.
- Aisha saved CIIE's "Startup Funding 101", whose registration closes within 24 hours, which triggers a **deadline alert**.
- Aisha has a **reminder that fires 2 minutes after the first launch** (the demo tip in section 14). It pops up as a toast if she is logged in. Otherwise it appears as an "overdue" reminder at her next login.
- The Sports Club's Inter-Hostel Futsal Cup is **full** (2/2 seats).
- There are two **pending** submissions for the admin to approve (ACM, Treble) and one **rejected** Treble event to edit and resubmit.

---

## 2. Architecture

```
src/campuscue/
  app/          Main, AppController (navigation/session), AppContext (composition root), DataSeeder
  gui/          MainFrame, LoginPanel, RegisterPanel, BaseDashboard → Student/Club/AdminDashboard,
                EventBrowserPanel, EventDetailsDialog, EventFormDialog, CalendarPanel, NotificationPanel,
                StudentHomePanel, MyRegistrationsPanel, SavedEventsPanel, RemindersPanel, ReminderDialog,
                ManagedEventsPanel, PendingApprovalsPanel, UserManagementPanel, AdminOverviewPanel,
                EventTableModel, UIStyle, Toast, ChangePasswordDialog, ExportHelper …
  service/      AuthenticationService, UserService, EventService, RegistrationService, BookmarkService,
                CalendarService, ReminderService, NotificationService, RecommendationService (+3 strategies),
                ExportService, ClubService, Guard
  repository/   CsvRepository<T> (generic base) → Club/User/Event/Registration/Bookmark/Reminder/
                Notification/EventUpdate repositories
  model/        User → Student, ClubRepresentative, Admin;  Event → Workshop, Conference, ClubEvent;
                EventFactory; Registration, Bookmark, Reminder, Notification, EventUpdate; enums; value objects
  interfaces/   ReminderServiceInterface, NotificationListener, EventRecommendationStrategy
  util/         CSVHandler, FileManager, IDGenerator, DateValidator, DateTimeUtil, PasswordUtil
  exceptions/   CampusCueException → Validation/InvalidEvent, Authentication, Authorization,
                DuplicateRegistration, DuplicateBookmark, EventFull, RegistrationClosed, NotFound, DataAccess
test/campuscue/ CampusCueTests (plain-Java test runner covering the blueprint test plan)
```

Rules from blueprint section 3.3, and how they are enforced:
- **Only `FileManager`, `CSVHandler` and the repositories touch files.** The GUI never reads CSV files directly.
- **Constructor injection everywhere.** `AppContext` builds and wires every object once, and there is no global static state.
- **Role checks live in the services** (`Guard`, `User.canManageEvent()`, and so on), so a hidden button is never the only protection.
- **Safe writes.** Each write goes to a temp file, then replaces the original, keeping a rolling `.bak`. If a write fails, the repository reloads from disk and the GUI shows an error instead of a success message.
- **Proper CSV parsing.** RFC-4180 quoting handles commas, quotes and newlines inside fields.
- **Threading.** Reminders run on a `ScheduledExecutorService` daemon thread. UI updates are always posted to the EDT with `SwingUtilities.invokeLater`. The scheduler is shut down on exit.
- **Performance.** Every file is parsed once into an in-memory `LinkedHashMap` cache, so table repaints never re-read files.

### OOP concept map (for the viva)
| Concept | Where to point |
|---|---|
| Encapsulation | Private fields with validated setters in `model/User.java` and `model/Event.java` |
| Inheritance | `Student/ClubRepresentative/Admin extends User`; `Workshop/Conference/ClubEvent extends Event`; `XRepository extends CsvRepository<T>`; `StudentDashboard extends BaseDashboard`; exception hierarchy |
| Abstraction | `abstract class User`, `abstract class Event`, `abstract class CsvRepository<T>`, `abstract class BaseDashboard` |
| Polymorphism / overriding | `displayDashboard()` (shown in the top bar), `displayDetails()` (event dialog), `canManageEvent()` (authorisation), `copyAs()`, `fromRecord()/toRecord()` |
| Interfaces | `ReminderServiceInterface`, `NotificationListener`, `EventRecommendationStrategy`, `Refreshable` |
| Generics | `CsvRepository<T>` |
| Collections | `LinkedHashMap` caches, `HashMap` counts/indexing, `HashSet`/`LinkedHashSet` for de-duplicating recipients and interests, `ArrayList` results, `CopyOnWriteArrayList` listeners, `ConcurrentHashMap` scheduled tasks |
| Exceptions | 11 custom exceptions; `UIStyle.attempt()` shows success only when no exception occurred |
| Multithreading | `ReminderService` (`ScheduledExecutorService`, `synchronized trigger()`), synchronized repositories, EDT marshalling |
| Event handling | Swing `ActionListener`s, mouse listeners, `DocumentListener` (live search), `javax.swing.Timer` (countdowns) |
| File handling | `FileManager` (NIO `Files`, temp-file replace, backups), `CSVHandler` |
| Design patterns | **Observer**: `EventService` → `NotificationListener` (`NotificationService`, `ReminderService`). **Strategy**: recommendation strategies. **Factory Method**: `EventFactory`. **Template Method**: `CsvRepository`, `BaseDashboard`. **Composition root**: `AppContext` |

---

## 3. File schema (`data/`)
```
clubs.csv           clubId,name,group,category,description
users.csv           userId,name,email,passwordHash,role,clubId,clubName,interests,active,createdAt
events.csv          eventId,title,description,category,eventType,date,startTime,endTime,venue,capacity,
                    registrationDeadline,status,organiserId,instructor,duration,speaker,conferenceType,
                    clubName,activityType,adminNote,createdAt
registrations.csv   registrationId,studentId,eventId,status,registeredAt
bookmarks.csv       bookmarkId,studentId,eventId,bookmarkedAt
reminders.csv       reminderId,studentId,eventId,reminderTime,triggered,status
notifications.csv   notificationId,userId,eventId,message,timestamp,isRead,notificationType
event_updates.csv   updateId,eventId,updateType,oldValue,newValue,updatedAt,updatedBy
```
Formats are ISO: dates as `yyyy-MM-dd`, times as `HH:mm`, timestamps as `yyyy-MM-dd'T'HH:mm:ss`. Passwords are stored as `pbkdf2$iterations$salt$hash` (PBKDF2WithHmacSHA256).

Missing files are recreated with headers. Malformed rows are skipped, listed in a startup dialog, and the damaged file is backed up as `backups/<file>.<timestamp>.malformed.bak`.

---

## 4. Testing
`test.bat` runs **33 automated tests**, all passing. They cover blueprint tests **T01–T18** plus CSV round-trips, password hashing, adjacency/overlap logic, deadline alerts, recommendations, ICS export and the club directory.
Each test uses a fresh temporary data folder and a controllable clock, so deadline and reminder cases run instantly.
GUI tests (navigation, forms, messages) are manual. Use the demo script in blueprint section 14 with the seeded accounts. Screenshots of every screen are in `docs/screenshots/`.

---

## 5. Changes from the blueprint (flagged for team review)

These are deliberate improvements made while building. Please review them and update the report and UML to match.

**Data schema**
1. **`users.csv` has three more columns: `clubName`, `interests` and `createdAt`.** The blueprint schema had nowhere to store `ClubRepresentative.clubName` or `Student.interests`, which the recommendation strategy needs.
2. **`notifications.csv` uses `userId` instead of `studentId`, and adds `eventId`.** Under UC13, club reps and admins also receive notifications (approvals, new submissions). `eventId` links a message to its event and stops duplicate deadline alerts.
3. **`events.csv` adds `adminNote` and `createdAt`.** `adminNote` stores the rejection or cancellation reason (blueprint 4.5: "retain the record for organiser feedback"). `createdAt` orders the approval queue.
4. **`event_updates.csv` adds `updatedBy`**, so the audit trail records who made each change.
5. **`registrationDeadline` is a date-time**, not just a date, so a deadline such as "23:59 the day before" can be expressed.

**Business rules (blueprint 4.5 left these as "according to policy")**

6. **Club representative sign-ups start inactive** until an admin activates them (Users screen). Otherwise anyone could publish events in a club's name. Admin accounts cannot be self-registered, and an admin cannot deactivate their own account.
7. **Admin-created events are published immediately**; there is no point in an admin approving their own event.
8. **Edit policy:**
   - Editing a **rejected** event resubmits it as PENDING.
   - Editing an **approved** event keeps it live. Registered and saved students are notified of reschedules, venue changes and detail changes.
   - Cancelled or finished events cannot be edited, and the event type cannot change after submission.
   - Capacity cannot be reduced below the number of current registrations.
9. **When an event is cancelled,** registrations are kept as history, but all reminders for it are cancelled automatically (Observer).
10. **Deadline alerts (F12)** fire once for *saved but not registered* events whose registration closes within 24 hours. They are checked at login and every 10 minutes.
11. **Reminders** are scheduled for the logged-in student. Reminders that fall due while the app is closed, or while someone else is logged in, are delivered at that student's next login and marked as missed (matches blueprint 8.3).
12. **When an event is approved,** students whose interests match it get a "Recommendation" notification. This is a small addition on top of F14.

**Design / code structure**

13. **There are a few more classes than listed in section 7:**
    - `UserService` (admin user management), `BookmarkService` and `ExportService` (F16)
    - `CsvRepository<T>` (a generic base that removes duplicated code across the 7 repositories) and `EventUpdateRepository`
    - extra exceptions: `AuthorizationException`, `ValidationException`, `NotFoundException`, `DuplicateBookmarkException`, `RegistrationClosedException`, `DataAccessException`, all under a common `CampusCueException`
    - `AppContext` (composition root) and `DataSeeder`
14. **Domain actions such as `Student.registerForEvent()` and `Admin.approveEvent()` live in the services, not the model classes.** This follows the blueprint's own rule that services enforce business rules. Models instead expose polymorphic permission hooks (`canManageEvent`, `canApproveEvents`, `canManageUsers`). `displayDashboard()` returns a summary string, so model classes stay free of Swing.
15. **GUI naming changed** because blueprint 9.1 asks for one main JFrame:
    - `LoginFrame`/`RegisterFrame` became `LoginPanel`/`RegisterPanel` inside `MainFrame`
    - `EventPanel` became `EventBrowserPanel`
    - `EventDetailsPanel` became `EventDetailsDialog`
16. **Tests are a plain-Java runner instead of JUnit**, so the project stays "Java only, no external libraries".
17. **The source is Java 8-compatible**, so it builds and runs on any lab machine with Java 8 or newer.

**Club directory (v1.1)**

18. **New `Club` entity, `clubs.csv`, `ClubRepository` and `ClubService`.** These hold the official list of the 29 BITS Pilani Dubai clubs and associations. Club reps must pick an official club, from a dropdown at sign-up and in the admin's "Add club representative" dialog, so nobody can invent a club.
19. **New "Clubs" screen for all roles.** It lists every club with its description and upcoming events.
20. **More event categories:** Science, Finance, Dance, Drama, Design, Photography, Literary, Quiz, Fashion and Gaming, one for each kind of club.
21. **Combined chapters are one club each:** "ACM & ACM-W" and "IEEE & WIE". GDGoC and MTC are two separate clubs.
22. **Event ownership is per club, not per person.** Any representative of a club can edit and cancel that club's events and see their registrants (`EventAccessPolicy`). Reps of other clubs are refused at the service layer, and admins can manage everything.
23. **All accounts use the university domain `@dubai.bits-pilani.ac.in`.** Sign-up and the admin's "Add club representative" both reject other addresses.

---

## 6. Known limitations (v1)
- CSV storage is for a single local user and has no transactions or multi-machine sync (blueprint 13.3).
- Reminders only pop up while the app is running. Missed ones appear at the next login.
- The GUI was verified by rendering every screen and by service-level tests. Run the full click-through demo on the presentation machine before the viva.
- Report items still to do: team names and roll numbers, final UML updated to the classes above, and screenshots (starters are in `docs/screenshots/`).
