package campuscue;

import campuscue.app.AppContext;
import campuscue.app.DataSeeder;
import campuscue.exceptions.AuthenticationException;
import campuscue.exceptions.AuthorizationException;
import campuscue.exceptions.DataAccessException;
import campuscue.exceptions.DuplicateBookmarkException;
import campuscue.exceptions.DuplicateRegistrationException;
import campuscue.exceptions.EventFullException;
import campuscue.exceptions.InvalidEventException;
import campuscue.exceptions.RegistrationClosedException;
import campuscue.exceptions.ValidationException;
import campuscue.model.Admin;
import campuscue.model.Event;
import campuscue.model.EventStatus;
import campuscue.model.EventType;
import campuscue.model.Notification;
import campuscue.model.NotificationType;
import campuscue.model.Reminder;
import campuscue.model.Role;
import campuscue.model.Student;
import campuscue.model.User;
import campuscue.model.UserRegistrationData;
import campuscue.model.Workshop;
import campuscue.util.CSVHandler;
import campuscue.util.DateValidator;
import campuscue.util.PasswordUtil;

import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Self-contained test runner for the blueprint test plan (section 12), written
 * in plain Java so the project needs no external libraries. Each test runs
 * against a fresh temporary data folder seeded with the demo data, using a
 * controllable clock so deadlines and reminders can be tested instantly.
 * <p>
 * Run: {@code java -cp out campuscue.CampusCueTests}
 */
public final class CampusCueTests {

    private static int passed;
    private static int failed;

    /** A clock the tests can move forward. */
    static final class MutableClock extends Clock {
        private Instant instant;
        private final ZoneId zone = ZoneId.systemDefault();

        MutableClock(Instant start) {
            this.instant = start;
        }

        void advance(Duration d) {
            instant = instant.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }

    @FunctionalInterface
    interface TestBody {
        void run(Fixture f) throws Exception;
    }

    /** Fresh seeded data folder + context per test. */
    static final class Fixture {
        final Path dir;
        final MutableClock clock;
        AppContext ctx;

        Fixture() throws Exception {
            dir = Files.createTempDirectory("campuscue-test").resolve("data");
            clock = new MutableClock(Instant.now());
            ctx = AppContext.create(dir, clock);
            DataSeeder.seedIfEmpty(ctx);
        }

        User login(String email, String password) throws AuthenticationException {
            return ctx.getAuthService().login(email, password);
        }

        User admin() throws AuthenticationException {
            return login(DataSeeder.ADMIN_EMAIL, DataSeeder.ADMIN_PASSWORD);
        }

        User aisha() throws AuthenticationException {
            return login("aisha@dubai.bits-pilani.ac.in", DataSeeder.STUDENT_PASSWORD);
        }

        User rahul() throws AuthenticationException {
            return login("rahul@dubai.bits-pilani.ac.in", DataSeeder.STUDENT_PASSWORD);
        }

        User codingRep() throws AuthenticationException {
            return login("acm@dubai.bits-pilani.ac.in", DataSeeder.CLUB_PASSWORD);
        }

        User musicRep() throws AuthenticationException {
            return login("treble@dubai.bits-pilani.ac.in", DataSeeder.CLUB_PASSWORD);
        }

        Event event(String title) {
            for (Event e : allEvents()) {
                if (e.getTitle().equals(title)) {
                    return e;
                }
            }
            throw new AssertionError("No seeded event " + title);
        }

        List<Event> allEvents() {
            try {
                return ctx.getEventService().getAllEvents(admin());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        Workshop validWorkshop() {
            Workshop w = (Workshop) ctx.getEventService().newDraft(EventType.WORKSHOP);
            LocalDateTime day = LocalDateTime.now(clock).plusDays(6);
            w.setTitle("Test, \"quoted\" workshop");
            w.setCategory("Technical");
            w.setDescription("Line one\nline two, with comma");
            w.setDate(day.toLocalDate());
            w.setStartTime(LocalTime.of(9, 0));
            w.setEndTime(LocalTime.of(11, 0));
            w.setVenue("Room 101");
            w.setCapacity(10);
            w.setRegistrationDeadline(day.minusDays(1));
            w.setInstructor("Prof. Test");
            return w;
        }

        void close() {
            ctx.shutdown();
            deleteQuietly(dir.getParent());
        }
    }

    public static void main(String[] args) {
        test("CSV round-trip keeps commas, quotes and newlines", f -> {
            List<String> fields = Arrays.asList("plain", "a,b", "say \"hi\"", "multi\nline", "", " padded ");
            List<List<String>> parsed = CSVHandler.parse(new StringReader(CSVHandler.toLine(fields) + "\r\n"));
            check(parsed.size() == 1 && parsed.get(0).equals(fields), "parsed " + parsed);
        });
        test("Password hashing is salted and verifiable", f -> {
            String h1 = PasswordUtil.hash("Secret123");
            String h2 = PasswordUtil.hash("Secret123");
            check(!h1.equals(h2), "same hash twice");
            check(PasswordUtil.verify("Secret123", h1), "verify failed");
            check(!PasswordUtil.verify("secret123", h1), "wrong password accepted");
        });
        test("Adjacent events do not overlap (8.4)", f -> {
            LocalDateTime d = LocalDateTime.now();
            check(!DateValidator.overlaps(d.toLocalDate(), LocalTime.of(10, 0), LocalTime.of(11, 0),
                    d.toLocalDate(), LocalTime.of(11, 0), LocalTime.of(12, 0)), "adjacent overlap");
            check(DateValidator.overlaps(d.toLocalDate(), LocalTime.of(10, 0), LocalTime.of(11, 30),
                    d.toLocalDate(), LocalTime.of(11, 0), LocalTime.of(12, 0)), "overlap missed");
        });
        test("T01 valid login opens the right role", f -> {
            check(f.admin() instanceof Admin, "admin");
            check(f.aisha().getRole() == Role.STUDENT, "student");
        });
        test("T02 wrong password is rejected", f -> expect(AuthenticationException.class,
                () -> f.login("aisha@dubai.bits-pilani.ac.in", "wrong-pass1")));
        test("T02b inactive club rep cannot log in until activated", f -> {
            expect(AuthenticationException.class, () -> f.login("newrep@dubai.bits-pilani.ac.in", DataSeeder.CLUB_PASSWORD));
            User admin = f.admin();
            User drama = f.ctx.getUserService().listUsers(admin).stream()
                    .filter(u -> u.getEmail().equals("newrep@dubai.bits-pilani.ac.in")).findFirst().get();
            f.ctx.getUserService().setActive(admin, drama.getUserId(), true);
            check(f.login("newrep@dubai.bits-pilani.ac.in", DataSeeder.CLUB_PASSWORD).isActive(), "activated");
        });
        test("T03 student cannot approve events (service-level check)", f -> {
            User s = f.aisha();
            String pendingId = f.event("Git & GitHub Essentials").getEventId();
            expect(AuthorizationException.class, () -> f.ctx.getEventService().approveEvent(s, pendingId));
            expect(AuthorizationException.class, () -> f.ctx.getUserService().listUsers(s));
        });
        test("T04 club rep submission is saved as PENDING", f -> {
            Event e = f.ctx.getEventService().createEvent(f.codingRep(), f.validWorkshop());
            check(e.getStatus() == EventStatus.PENDING, "status " + e.getStatus());
            check(!f.ctx.getEventService().getPublicEvents().contains(e), "pending event is public");
            // persisted exactly, including the comma/quote/newline text
            AppContext reloaded = AppContext.create(f.dir, f.clock);
            Event again = reloaded.getEventService().findById(e.getEventId()).get();
            check(again.getTitle().equals(e.getTitle()) && again.getDescription().equals(e.getDescription()),
                    "CSV round trip of event text");
            reloaded.shutdown();
        });
        test("T05 approved event appears in the public list and notifies the organiser", f -> {
            User rep = f.codingRep();
            Event e = f.ctx.getEventService().createEvent(rep, f.validWorkshop());
            f.ctx.getEventService().approveEvent(f.admin(), e.getEventId());
            check(f.ctx.getEventService().getPublicEvents().contains(e), "not public");
            check(f.ctx.getNotificationService().exists(rep.getUserId(), e.getEventId(), NotificationType.APPROVAL),
                    "organiser not notified");
        });
        test("T06 duplicate registration is rejected", f -> {
            User s = f.aisha();
            String id = f.event("Intro to Machine Learning with Java").getEventId();
            expect(DuplicateRegistrationException.class, () -> f.ctx.getRegistrationService().register(s, id));
        });
        test("T07 registration to a full event is rejected", f -> {
            User s = f.ctx.getAuthService().register(new UserRegistrationData("New Student", "new@dubai.bits-pilani.ac.in",
                    "Password1", Role.STUDENT, "", ""));
            String id = f.event("Inter-Hostel Futsal Cup").getEventId();
            expect(EventFullException.class, () -> f.ctx.getRegistrationService().register(s, id));
        });
        test("T08 registration after the deadline is rejected", f -> {
            User s = f.rahul();
            Event e = f.event("Careers in Tech: Industry Panel");
            f.clock.advance(Duration.between(LocalDateTime.now(f.clock), e.getRegistrationDeadline()).plusMinutes(1));
            expect(RegistrationClosedException.class, () -> f.ctx.getRegistrationService().register(s, e.getEventId()));
        });
        test("T09 duplicate bookmark is prevented", f -> {
            User s = f.aisha();
            String id = f.event("Careers in Tech: Industry Panel").getEventId(); // seeded bookmark
            expect(DuplicateBookmarkException.class, () -> f.ctx.getBookmarkService().addBookmark(s, id));
        });
        test("T10 overlapping registered events are detected", f -> {
            check(f.ctx.getCalendarService().checkConflicts(f.aisha().getUserId()).size() == 1, "conflict count");
            check(f.ctx.getCalendarService().checkConflicts(f.rahul().getUserId()).isEmpty(), "false conflict");
        });
        test("T11 due reminder creates an in-app notification", f -> {
            User s = f.rahul();
            Event e = f.event("Open Mic Night");
            Reminder r = f.ctx.getReminderService().createReminder(s, e.getEventId(),
                    LocalDateTime.now(f.clock).plusMinutes(5));
            check(!r.isTriggered(), "fired early");
            f.clock.advance(Duration.ofMinutes(6));
            check(f.ctx.getReminderService().processDueReminders(s.getUserId()) == 1, "not fired");
            check(f.ctx.getNotificationService().exists(s.getUserId(), e.getEventId(), NotificationType.REMINDER),
                    "no notification");
            check(f.ctx.getReminderService().processDueReminders(s.getUserId()) == 0, "fired twice");
        });
        test("T12a reminder that fell due before login is surfaced at login", f -> {
            Student s = (Student) f.aisha();
            f.clock.advance(Duration.ofMinutes(3)); // seeded reminder (+2 min) is now due
            List<Reminder> overdue = f.ctx.getReminderService().startSession(s);
            check(overdue.size() == 1, "overdue " + overdue.size());
        });
        test("T12 after restart, future reminders are rescheduled and overdue ones surfaced", f -> {
            Student s = (Student) f.aisha();
            Event e = f.event("Careers in Tech: Industry Panel");
            f.ctx.getReminderService().createReminder(s, e.getEventId(), e.getStartDateTime().minusHours(1));
            f.ctx.shutdown();
            f.clock.advance(Duration.ofMinutes(10)); // "app was closed" – seeded reminder fell due
            f.ctx = AppContext.create(f.dir, f.clock);
            Student again = (Student) f.aisha();
            List<Reminder> overdue = f.ctx.getReminderService().startSession(again);
            check(overdue.size() == 1, "overdue " + overdue.size());
            check(f.ctx.getReminderService().getScheduledCount() == 1, "scheduled "
                    + f.ctx.getReminderService().getScheduledCount());
            check(f.ctx.getNotificationService().getNotifications(again).stream()
                    .anyMatch(n -> n.getType() == NotificationType.REMINDER), "no reminder notification");
        });
        test("T13 cancelling an event notifies registered students and cancels reminders", f -> {
            Event e = f.event("Intro to Machine Learning with Java");
            f.ctx.getEventService().cancelEvent(f.admin(), e.getEventId(), "Instructor unavailable");
            User s = f.aisha();
            List<Notification> list = f.ctx.getNotificationService().getNotifications(s);
            check(list.stream().anyMatch(n -> n.getType() == NotificationType.EVENT_CANCELLED
                    && n.getEventId().equals(e.getEventId())), "student not notified");
            check(f.ctx.getReminderService().getPendingCount(s.getUserId()) == 0, "reminder still active");
            check(!f.ctx.getEventService().getPublicEvents().contains(e), "cancelled still public");
        });
        test("T13b rescheduling notifies registered students", f -> {
            User rep = f.codingRep();
            Event e = f.event("Intro to Machine Learning with Java").copy();
            e.setStartTime(LocalTime.of(14, 0));
            e.setEndTime(LocalTime.of(16, 0));
            f.ctx.getEventService().updateEvent(rep, e);
            check(f.ctx.getNotificationService().exists(f.aisha().getUserId(), e.getEventId(),
                    NotificationType.EVENT_UPDATE), "no update notification");
            check(f.ctx.getCalendarService().checkConflicts(f.aisha().getUserId()).isEmpty(), "conflict should be gone");
        });
        test("T14 end time before start time is rejected", f -> {
            Workshop w = f.validWorkshop();
            w.setEndTime(LocalTime.of(8, 0));
            expect(InvalidEventException.class, () -> f.ctx.getEventService().createEvent(f.codingRep(), w));
            Workshop past = f.validWorkshop();
            past.setDate(LocalDateTime.now(f.clock).minusDays(2).toLocalDate());
            expect(InvalidEventException.class, () -> f.ctx.getEventService().createEvent(f.codingRep(), past));
        });
        test("T15 malformed CSV rows are skipped, reported and backed up", f -> {
            int seeded = f.allEvents().size();
            f.ctx.shutdown();
            Path events = f.dir.resolve("events.csv");
            Files.write(events, "EVT9999,broken row,\"unterminated\r\nnot,enough,fields\r\n"
                    .getBytes(StandardCharsets.UTF_8), StandardOpenOption.APPEND);
            f.ctx = AppContext.create(f.dir, f.clock);
            check(!f.ctx.getLoadWarnings().isEmpty(), "no warnings");
            check(f.ctx.getEventService().getAllEvents(f.admin()).size() == seeded, "valid rows lost");
            try (Stream<Path> s = Files.list(f.dir.getParent().resolve("backups"))) {
                check(s.anyMatch(p -> p.getFileName().toString().contains("malformed")), "no backup");
            }
        });
        test("T15b missing files are recreated with headers", f -> {
            f.ctx.shutdown();
            Files.delete(f.dir.resolve("bookmarks.csv"));
            f.ctx = AppContext.create(f.dir, f.clock);
            check(Files.readAllLines(f.dir.resolve("bookmarks.csv")).get(0).startsWith("bookmarkId"), "no header");
        });
        test("T16 a failed write is reported and not applied", f -> {
            User s = f.rahul();
            String id = f.event("Careers in Tech: Industry Panel").getEventId();
            File file = f.dir.resolve("registrations.csv").toFile();
            int before = f.ctx.getRegistrationService().countActive(id);
            check(file.setReadOnly(), "could not make file read-only");
            try {
                expect(DataAccessException.class, () -> f.ctx.getRegistrationService().register(s, id));
                check(f.ctx.getRegistrationService().countActive(id) == before, "change applied in memory");
            } finally {
                file.setWritable(true);
            }
        });
        test("T17 club rep cannot edit another club's event", f -> {
            Event other = f.event("Open Mic Night").copy(); // Music Society
            other.setVenue("Hacked venue");
            expect(AuthorizationException.class, () -> f.ctx.getEventService().updateEvent(f.codingRep(), other));
        });
        test("T17b rejected event is resubmitted as PENDING after edit", f -> {
            Event jam = f.event("Late Night Jam").copy();
            jam.setStartTime(LocalTime.of(19, 0));
            jam.setEndTime(LocalTime.of(21, 30));
            Event saved = f.ctx.getEventService().updateEvent(f.musicRep(), jam);
            check(saved.getStatus() == EventStatus.PENDING, "status " + saved.getStatus());
        });
        test("T18 cancelling a registration releases the seat", f -> {
            User s = f.aisha();
            String id = f.event("Inter-Hostel Futsal Cup").getEventId();
            check(f.ctx.getRegistrationService().checkAvailability(id) == 0, "should be full");
            f.ctx.getRegistrationService().cancel(s, id);
            check(f.ctx.getRegistrationService().checkAvailability(id) == 1, "seat not released");
            f.ctx.getRegistrationService().register(s, id); // can register again
        });
        test("F12 deadline alert for a saved event closing within 24h (once)", f -> {
            String sid = f.aisha().getUserId();
            check(f.ctx.getReminderService().generateDeadlineAlerts(sid) == 1, "alert not created");
            check(f.ctx.getReminderService().generateDeadlineAlerts(sid) == 0, "alert duplicated");
        });
        test("F14 recommendations exclude registered/saved events and follow interests", f -> {
            Student s = (Student) f.aisha();
            List<Event> rec = f.ctx.getRecommendationService().recommend(s, 10);
            for (Event e : rec) {
                check(!f.ctx.getRegistrationService().isRegistered(s.getUserId(), e.getEventId()), "registered shown");
                check(!f.ctx.getBookmarkService().isBookmarked(s.getUserId(), e.getEventId()), "saved shown");
            }
        });
        test("F16 ICS export is well formed", f -> {
            String ics = f.ctx.getExportService().buildIcs(f.ctx.getEventService().getPublicEvents());
            check(ics.startsWith("BEGIN:VCALENDAR\r\n") && ics.trim().endsWith("END:VCALENDAR"), "envelope");
            check(ics.contains("BEGIN:VEVENT"), "no events");
        });
        test("Clubs: 29 official clubs; real events mirrored into semester 2", f -> {
            List<campuscue.model.Club> clubs = f.ctx.getClubService().getClubs();
            check(clubs.size() == 29, "clubs " + clubs.size());
            // the real email events are mirrored into semester 2 (Feb–early Jun) on the same weekday
            Event gdg = f.event("GDG Essentials"); // email date: Thu 3 Sep
            check(gdg.getDate().getDayOfWeek() == java.time.DayOfWeek.THURSDAY, "weekday kept");
            List<String> demo = Arrays.asList("Intro to Machine Learning with Java", "Hackathon Prep Bootcamp",
                    "Careers in Tech: Industry Panel", "Open Mic Night", "Inter-Hostel Futsal Cup",
                    "Startup Funding 101", "Git & GitHub Essentials", "Battle of the Bands", "Late Night Jam");
            int mirrored = 0;
            for (Event e : f.allEvents()) {
                if (!demo.contains(e.getTitle())) { // calendar rows only
                    int m = e.getDate().getMonthValue();
                    check(m >= 2 && m <= 6, e.getTitle() + " is in month " + m);
                    mirrored++;
                }
            }
            check(mirrored >= 60, "mirrored " + mirrored);
            check(campuscue.app.DataSeeder.expandDates("on {+1} and {-2}", java.time.LocalDate.of(2027, 2, 4))
                    .equals("on 5 Feb and 2 Feb"), "date tokens");
        });
        test("Clubs: representatives must pick an official club", f -> {
            expect(ValidationException.class, () -> f.ctx.getAuthService().register(new UserRegistrationData(
                    "Someone", "someone@dubai.bits-pilani.ac.in", "Password1", Role.CLUB_REP, "Made-up Club", "")));
            User rep = f.ctx.getAuthService().register(new UserRegistrationData("Someone", "someone@dubai.bits-pilani.ac.in",
                    "Password1", Role.CLUB_REP, "the guild (gaming & esports)", ""));
            check(((campuscue.model.ClubRepresentative) rep).getClubId().equals("CLB-GUILD"), "club id");
        });
        test("Accounts must use a @dubai.bits-pilani.ac.in email", f -> {
            expect(ValidationException.class, () -> f.ctx.getAuthService().register(new UserRegistrationData(
                    "Outsider", "outsider@gmail.com", "Password1", Role.STUDENT, "", "")));
            check(f.ctx.getAuthService().register(new UserRegistrationData("Insider",
                    "f20259999@dubai.bits-pilani.ac.in", "Password1", Role.STUDENT, "", "")).isActive(), "student");
        });
        test("Only the organising club (and admins) can manage an event and see its registrants", f -> {
            String ml = f.event("Intro to Machine Learning with Java").getEventId(); // ACM event, Aisha registered
            // another club's rep is refused
            expect(AuthorizationException.class, () -> f.ctx.getRegistrationService().getRegistrants(f.musicRep(), ml));
            check(!f.ctx.getEventService().getManagedEvents(f.musicRep()).stream()
                    .anyMatch(e -> e.getEventId().equals(ml)), "Treble sees ACM's event in My events");
            // the creating rep and the admin are allowed
            check(f.ctx.getRegistrationService().getRegistrants(f.codingRep(), ml).size() == 1, "ACM rep registrants");
            check(f.ctx.getRegistrationService().getRegistrants(f.admin(), ml).size() == 1, "admin registrants");
            // a second ACM representative manages the same club events
            f.ctx.getUserService().createClubRepresentative(f.admin(), new UserRegistrationData("Second ACM Rep",
                    "acm2@dubai.bits-pilani.ac.in", "Password1", Role.CLUB_REP, "ACM & ACM-W", ""));
            User acm2 = f.login("acm2@dubai.bits-pilani.ac.in", "Password1");
            check(f.ctx.getRegistrationService().getRegistrants(acm2, ml).size() == 1, "second ACM rep registrants");
            check(f.ctx.getEventService().getManagedEvents(acm2).stream()
                    .anyMatch(e -> e.getEventId().equals(ml)), "second ACM rep missing club event");
            // and cannot touch another club's event
            Event openMic = f.event("Open Mic Night").copy();
            openMic.setVenue("Hijacked");
            expect(AuthorizationException.class, () -> f.ctx.getEventService().updateEvent(acm2, openMic));
            expect(AuthorizationException.class,
                    () -> f.ctx.getEventService().cancelEvent(acm2, openMic.getEventId(), "no"));
        });

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }

    // ------------------------------------------------------------- helpers

    private static void test(String name, TestBody body) {
        Fixture f = null;
        try {
            f = new Fixture();
            body.run(f);
            passed++;
            System.out.println("PASS  " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("FAIL  " + name + "  ->  " + t);
        } finally {
            if (f != null) {
                f.close();
            }
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    @FunctionalInterface
    interface Call {
        void run() throws Exception;
    }

    private static void expect(Class<? extends Throwable> type, Call call) {
        try {
            call.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return;
            }
            throw new AssertionError("expected " + type.getSimpleName() + " but got " + t);
        }
        throw new AssertionError("expected " + type.getSimpleName() + " but nothing was thrown");
    }

    private static void deleteQuietly(Path root) {
        try (Stream<Path> walk = Files.walk(root)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                p.toFile().setWritable(true);
                p.toFile().delete();
            });
        } catch (IOException ignored) {
            // temp folder; best effort
        }
    }
}
