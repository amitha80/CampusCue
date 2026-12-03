package campuscue.service;

import campuscue.exceptions.AuthorizationException;
import campuscue.exceptions.CampusCueException;
import campuscue.exceptions.DataAccessException;
import campuscue.exceptions.NotFoundException;
import campuscue.exceptions.ValidationException;
import campuscue.interfaces.NotificationListener;
import campuscue.interfaces.ReminderServiceInterface;
import campuscue.model.Bookmark;
import campuscue.model.Event;
import campuscue.model.EventChange;
import campuscue.model.EventStatus;
import campuscue.model.NotificationType;
import campuscue.model.Reminder;
import campuscue.model.ReminderStatus;
import campuscue.model.Student;
import campuscue.model.UpdateType;
import campuscue.model.User;
import campuscue.repository.BookmarkRepository;
import campuscue.repository.EventRepository;
import campuscue.repository.RegistrationRepository;
import campuscue.repository.ReminderRepository;
import campuscue.util.DateTimeUtil;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Custom reminders (UC07, F10) and registration-deadline alerts (F12).
 * <p>
 * Uses a {@link ScheduledExecutorService} on a background daemon thread, so
 * waiting reminders never block the Swing EDT. When a reminder fires it writes
 * a notification through {@link NotificationService}; the GUI is told via the
 * notification callback and must update itself on the EDT.
 * <p>
 * Reminders are scheduled only for the logged-in student. Reminders that
 * fell due while the app was closed (or another user was logged in) are fired
 * at the student's next login and reported as overdue (blueprint 8.3).
 */
public class ReminderService implements ReminderServiceInterface, NotificationListener {

    private static final Logger LOG = Logger.getLogger(ReminderService.class.getName());
    /** Bookmarked events whose deadline is within this window trigger an alert. */
    public static final Duration DEADLINE_ALERT_WINDOW = Duration.ofHours(24);
    private static final long DEADLINE_CHECK_MINUTES = 10;

    private final ReminderRepository reminders;
    private final EventRepository events;
    private final BookmarkRepository bookmarks;
    private final RegistrationRepository registrations;
    private final NotificationService notificationService;
    private final Clock clock;
    private final ScheduledExecutorService scheduler;
    private final Map<String, ScheduledFuture<?>> scheduled = new ConcurrentHashMap<>();
    private volatile String sessionStudentId;
    private volatile ScheduledFuture<?> deadlineTask;

    public ReminderService(ReminderRepository reminders, EventRepository events, BookmarkRepository bookmarks,
                           RegistrationRepository registrations, NotificationService notificationService,
                           Clock clock) {
        this.reminders = reminders;
        this.events = events;
        this.bookmarks = bookmarks;
        this.registrations = registrations;
        this.notificationService = notificationService;
        this.clock = clock;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "campuscue-reminders");
            t.setDaemon(true);
            return t;
        });
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    // ------------------------------------------------------------ session

    /**
     * Called after a student logs in: reloads reminders, fires overdue ones,
     * generates deadline alerts and starts the periodic deadline check.
     *
     * @return reminders that were overdue and have just been surfaced
     */
    public List<Reminder> startSession(Student student) throws CampusCueException {
        endSession();
        sessionStudentId = student.getUserId();
        List<Reminder> overdue = loadReminders(student.getUserId());
        generateDeadlineAlerts(student.getUserId());
        final String id = student.getUserId();
        deadlineTask = scheduler.scheduleAtFixedRate(() -> {
            try {
                generateDeadlineAlerts(id);
            } catch (RuntimeException | DataAccessException e) {
                LOG.log(Level.WARNING, "Deadline alert check failed", e);
            }
        }, DEADLINE_CHECK_MINUTES, DEADLINE_CHECK_MINUTES, TimeUnit.MINUTES);
        return overdue;
    }

    /** Called at logout: unschedules everything for the previous user. */
    public void endSession() {
        sessionStudentId = null;
        for (ScheduledFuture<?> f : scheduled.values()) {
            f.cancel(false);
        }
        scheduled.clear();
        if (deadlineTask != null) {
            deadlineTask.cancel(false);
            deadlineTask = null;
        }
    }

    /** Stops the scheduler thread when the application exits (blueprint 13.2). */
    public void shutdown() {
        endSession();
        scheduler.shutdownNow();
    }

    // ------------------------------------------------------------- commands

    /** UC07 – validates, persists and schedules a new reminder. */
    public Reminder createReminder(User actor, String eventId, LocalDateTime time) throws CampusCueException {
        Student s = Guard.requireStudent(actor);
        Event event = events.findById(eventId)
                .orElseThrow(() -> new NotFoundException("Event not found: " + eventId));
        if (event.getStatus() != EventStatus.APPROVED) {
            throw new ValidationException("Reminders can only be set for approved events.");
        }
        if (time == null) {
            throw new ValidationException("Please choose a reminder time.");
        }
        LocalDateTime t = time.withSecond(0).withNano(0);
        if (!t.isAfter(now())) {
            throw new ValidationException("The reminder time must be in the future.");
        }
        if (t.isAfter(event.getStartDateTime())) {
            throw new ValidationException("The reminder must be at or before the event start ("
                    + DateTimeUtil.display(event.getStartDateTime()) + ").");
        }
        for (Reminder r : reminders.findPendingByStudent(s.getUserId())) {
            if (r.getEventId().equals(eventId) && r.getReminderTime().equals(t)) {
                throw new ValidationException("You already have a reminder at that time for this event.");
            }
        }
        Reminder reminder = new Reminder(reminders.nextId(), s.getUserId(), eventId, t, false, ReminderStatus.ACTIVE);
        reminders.save(reminder);
        scheduleReminder(reminder);
        return reminder;
    }

    @Override
    public void scheduleReminder(Reminder reminder) {
        if (!reminder.isPending()) {
            return;
        }
        long delayMs = Duration.between(now(), reminder.getReminderTime()).toMillis();
        final String id = reminder.getReminderId();
        ScheduledFuture<?> old = scheduled.remove(id);
        if (old != null) {
            old.cancel(false);
        }
        ScheduledFuture<?> future = scheduler.schedule(() -> {
            scheduled.remove(id);
            try {
                trigger(id, false);
            } catch (RuntimeException | DataAccessException e) {
                LOG.log(Level.WARNING, "Reminder " + id + " failed", e);
            }
        }, Math.max(0, delayMs), TimeUnit.MILLISECONDS);
        scheduled.put(id, future);
    }

    @Override
    public void cancelReminder(User actor, String reminderId) throws CampusCueException {
        Student s = Guard.requireStudent(actor);
        Reminder r = reminders.findById(reminderId)
                .orElseThrow(() -> new NotFoundException("Reminder not found."));
        if (!r.getStudentId().equals(s.getUserId())) {
            throw new AuthorizationException("You can only cancel your own reminders.");
        }
        if (r.getStatus() == ReminderStatus.CANCELLED) {
            return;
        }
        r.cancel();
        reminders.save(r);
        ScheduledFuture<?> f = scheduled.remove(reminderId);
        if (f != null) {
            f.cancel(false);
        }
    }

    @Override
    public List<Reminder> loadReminders(String studentId) throws CampusCueException {
        List<Reminder> overdue = new ArrayList<>();
        LocalDateTime now = now();
        for (Reminder r : reminders.findPendingByStudent(studentId)) {
            if (!r.getReminderTime().isAfter(now)) {
                if (trigger(r.getReminderId(), true)) {
                    overdue.add(r);
                }
            } else {
                scheduleReminder(r);
            }
        }
        return overdue;
    }

    /** Fires every due reminder of a student right now (used at login and by tests). */
    public int processDueReminders(String studentId) throws DataAccessException {
        int fired = 0;
        for (Reminder r : reminders.findDue(studentId, now())) {
            if (trigger(r.getReminderId(), false)) {
                fired++;
            }
        }
        return fired;
    }

    /**
     * Fires one reminder if it is still active and not yet triggered.
     * Synchronized so the scheduler thread and a login on the EDT cannot fire
     * the same reminder twice.
     *
     * @return true when a notification was created
     */
    synchronized boolean trigger(String reminderId, boolean overdue) throws DataAccessException {
        Reminder r = reminders.findById(reminderId).orElse(null);
        if (r == null || !r.isPending()) {
            return false;
        }
        Event event = events.findById(r.getEventId()).orElse(null);
        if (event == null || event.getStatus() == EventStatus.CANCELLED) {
            r.cancel();
            reminders.save(r);
            return false;
        }
        String when = event.isUpcoming(now())
                ? "starts in " + DateTimeUtil.countdown(now(), event.getStartDateTime())
                : "started at " + DateTimeUtil.display(event.getStartDateTime());
        String message = "Reminder: \"" + event.getTitle() + "\" " + when + " at " + event.getVenue() + "."
                + (overdue ? " (This reminder was due at " + DateTimeUtil.display(r.getReminderTime())
                + " while you were away.)" : "");
        notificationService.sendNotification(r.getStudentId(), event.getEventId(), message, NotificationType.REMINDER);
        r.markTriggered();
        reminders.save(r);
        return true;
    }

    /**
     * F12 – for saved (bookmarked) events the student has not registered for,
     * warn once when the registration deadline is less than 24 hours away.
     */
    public int generateDeadlineAlerts(String studentId) throws DataAccessException {
        LocalDateTime now = now();
        int created = 0;
        for (Bookmark b : bookmarks.findByStudent(studentId)) {
            Event e = events.findById(b.getEventId()).orElse(null);
            if (e == null || !e.isRegistrationOpen(now)
                    || registrations.findActive(studentId, e.getEventId()).isPresent()
                    || e.isFull(registrations.countActive(e.getEventId()))) {
                continue;
            }
            Duration left = Duration.between(now, e.getRegistrationDeadline());
            if (left.compareTo(DEADLINE_ALERT_WINDOW) <= 0
                    && !notificationService.exists(studentId, e.getEventId(), NotificationType.DEADLINE_ALERT)) {
                notificationService.sendNotification(studentId, e.getEventId(),
                        "Registration for \"" + e.getTitle() + "\" closes in "
                                + DateTimeUtil.countdown(now, e.getRegistrationDeadline()) + " ("
                                + DateTimeUtil.display(e.getRegistrationDeadline()) + "). You saved it but have not registered.",
                        NotificationType.DEADLINE_ALERT);
                created++;
            }
        }
        return created;
    }

    // -------------------------------------------------------------- queries

    public List<Reminder> getReminders(User actor) throws AuthorizationException {
        Student s = Guard.requireStudent(actor);
        List<Reminder> list = reminders.findByStudent(s.getUserId());
        list.sort(Comparator.comparing(Reminder::getReminderTime).reversed());
        return list;
    }

    public int getPendingCount(String studentId) {
        return reminders.findPendingByStudent(studentId).size();
    }

    public int getScheduledCount() {
        return scheduled.size();
    }

    // ------------------------------------------------------------- observer

    /** Cancelled events: their active reminders are cancelled and unscheduled. */
    @Override
    public void onEventChanged(EventChange change) {
        if (!change.has(UpdateType.CANCELLED)) {
            return;
        }
        List<Reminder> affected = reminders.findPendingByEvent(change.getEvent().getEventId());
        for (Reminder r : affected) {
            r.cancel();
            ScheduledFuture<?> f = scheduled.remove(r.getReminderId());
            if (f != null) {
                f.cancel(false);
            }
        }
        try {
            reminders.saveAll(affected);
        } catch (DataAccessException e) {
            LOG.log(Level.WARNING, "Could not cancel reminders for " + change.getEvent().getEventId(), e);
        }
    }

    public String getSessionStudentId() {
        return sessionStudentId;
    }
}
