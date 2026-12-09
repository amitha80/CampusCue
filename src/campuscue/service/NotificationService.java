package campuscue.service;

import campuscue.exceptions.AuthorizationException;
import campuscue.exceptions.DataAccessException;
import campuscue.exceptions.NotFoundException;
import campuscue.interfaces.NotificationListener;
import campuscue.model.Bookmark;
import campuscue.model.Event;
import campuscue.model.EventChange;
import campuscue.model.EventStatus;
import campuscue.model.EventUpdate;
import campuscue.model.Notification;
import campuscue.model.NotificationType;
import campuscue.model.Registration;
import campuscue.model.Role;
import campuscue.model.Student;
import campuscue.model.UpdateType;
import campuscue.model.User;
import campuscue.repository.BookmarkRepository;
import campuscue.repository.NotificationRepository;
import campuscue.repository.RegistrationRepository;
import campuscue.repository.UserRepository;
import campuscue.util.DateTimeUtil;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Creates, stores and reads in-app notifications (F10, F15, UC13).
 * <p>
 * Implements {@link NotificationListener}: it observes {@link EventService}
 * and turns event changes into messages for the affected users. The GUI can
 * subscribe with {@link #addNewNotificationCallback(Consumer)} to refresh its
 * unread badge; callbacks may run on the scheduler thread, so GUI code must
 * hop to the Swing EDT itself.
 */
public class NotificationService implements NotificationListener {

    private static final Logger LOG = Logger.getLogger(NotificationService.class.getName());

    private final NotificationRepository notifications;
    private final UserRepository users;
    private final RegistrationRepository registrations;
    private final BookmarkRepository bookmarks;
    private final Clock clock;
    private final List<Consumer<Notification>> callbacks = new CopyOnWriteArrayList<>();

    public NotificationService(NotificationRepository notifications, UserRepository users,
                               RegistrationRepository registrations, BookmarkRepository bookmarks, Clock clock) {
        this.notifications = notifications;
        this.users = users;
        this.registrations = registrations;
        this.bookmarks = bookmarks;
        this.clock = clock;
    }

    public void addNewNotificationCallback(Consumer<Notification> callback) {
        callbacks.add(callback);
    }

    public void removeNewNotificationCallback(Consumer<Notification> callback) {
        callbacks.remove(callback);
    }

    /** Contract: {@code sendNotification(userId, message, type)}; eventId may be empty. */
    public Notification sendNotification(String userId, String eventId, String message, NotificationType type)
            throws DataAccessException {
        Notification n = new Notification(notifications.nextId(), userId, eventId, message,
                LocalDateTime.now(clock), false, type);
        notifications.save(n);
        fireCallbacks(n);
        return n;
    }

    /**
     * Sends one message to many users with a single file write. A loop of
     * {@link #sendNotification} calls rewrites notifications.csv once per user,
     * which is slow and, if one write fails, leaves the rest of the users without
     * the message; this way they all get it or none do.
     */
    private void sendToAll(List<String> userIds, String eventId, List<String> messages, List<NotificationType> types)
            throws DataAccessException {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Notification> batch = new ArrayList<>(userIds.size());
        for (int i = 0; i < userIds.size(); i++) {
            batch.add(new Notification(notifications.nextId(), userIds.get(i), eventId, messages.get(i), now,
                    false, types.get(i)));
        }
        notifications.saveAll(batch);
        for (Notification n : batch) {
            fireCallbacks(n);
        }
    }

    private void fireCallbacks(Notification n) {
        for (Consumer<Notification> cb : callbacks) {
            try {
                cb.accept(n);
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Notification callback failed", e);
            }
        }
    }

    public List<Notification> getNotifications(User actor) throws AuthorizationException {
        Guard.requireUser(actor);
        return notifications.findByUser(actor.getUserId());
    }

    public int getUnreadCount(String userId) {
        return notifications.findWhere(n -> n.getUserId().equals(userId) && !n.isRead()).size();
    }

    public boolean exists(String userId, String eventId, NotificationType type) {
        return notifications.exists(userId, eventId, type);
    }

    public void markAsRead(User actor, String notificationId)
            throws AuthorizationException, NotFoundException, DataAccessException {
        Guard.requireUser(actor);
        Notification n = notifications.findById(notificationId)
                .orElseThrow(() -> new NotFoundException("Notification not found."));
        if (!n.getUserId().equals(actor.getUserId())) {
            throw new AuthorizationException("You can only manage your own notifications.");
        }
        if (!n.isRead()) {
            n.markRead();
            notifications.save(n);
        }
    }

    public int markAllAsRead(User actor) throws AuthorizationException, DataAccessException {
        Guard.requireUser(actor);
        List<Notification> unread = notifications.findWhere(
                n -> n.getUserId().equals(actor.getUserId()) && !n.isRead());
        for (Notification n : unread) {
            n.markRead();
        }
        notifications.saveAll(unread);
        return unread.size();
    }

    // ------------------------------------------------------------- observer

    @Override
    public void onEventChanged(EventChange change) {
        Event event = change.getEvent();
        try {
            if (change.has(UpdateType.SUBMITTED) && event.getStatus() == EventStatus.PENDING
                    || change.has(UpdateType.RESUBMITTED)) {
                notifyAdmins(event, change.has(UpdateType.RESUBMITTED));
            }
            if (change.has(UpdateType.APPROVED)) {
                notifyOrganiser(change, "Your event \"" + event.getTitle() + "\" has been approved and is now public.");
                notifyInterestedStudents(event);
            }
            if (change.has(UpdateType.REJECTED)) {
                notifyOrganiser(change, "Your event \"" + event.getTitle() + "\" was rejected. Reason: "
                        + event.getAdminNote() + ". Edit it to resubmit.");
            }
            if (event.getStatus() == EventStatus.CANCELLED || event.getStatus() == EventStatus.APPROVED) {
                notifyAttendees(change);
            }
            if (change.has(UpdateType.CANCELLED) && !isOrganiser(change)) {
                notifyOrganiser(change, "Your event \"" + event.getTitle() + "\" was cancelled by an administrator."
                        + (event.getAdminNote().isEmpty() ? "" : " Reason: " + event.getAdminNote()));
            }
        } catch (DataAccessException e) {
            LOG.log(Level.WARNING, "Could not create notifications for " + event.getEventId(), e);
        }
    }

    private boolean isOrganiser(EventChange change) {
        return change.getActor() != null
                && change.getActor().getUserId().equals(change.getEvent().getOrganiserId());
    }

    private void notifyAdmins(Event event, boolean resubmitted) throws DataAccessException {
        String msg = (resubmitted ? "Resubmitted" : "New") + " event awaiting approval: \"" + event.getTitle()
                + "\" on " + DateTimeUtil.display(event.getDate()) + ".";
        for (User admin : users.findByRole(Role.ADMIN)) {
            if (admin.isActive()) {
                sendNotification(admin.getUserId(), event.getEventId(), msg, NotificationType.APPROVAL);
            }
        }
    }

    private void notifyOrganiser(EventChange change, String message) throws DataAccessException {
        String organiserId = change.getEvent().getOrganiserId();
        if (change.getActor() != null && change.getActor().getUserId().equals(organiserId)
                && !change.has(UpdateType.CANCELLED)) {
            return; // admins approving their own events do not need a message
        }
        sendNotification(organiserId, change.getEvent().getEventId(), message, NotificationType.APPROVAL);
    }

    /** F15 – registered and bookmarked students hear about cancellations and changes. */
    private void notifyAttendees(EventChange change) throws DataAccessException {
        Event event = change.getEvent();
        List<String> lines = new ArrayList<>();
        boolean cancelled = false;
        for (EventUpdate u : change.getUpdates()) {
            if (!u.getUpdateType().affectsAttendees()) {
                continue;
            }
            switch (u.getUpdateType()) {
                case CANCELLED:
                    cancelled = true;
                    lines.add("has been CANCELLED" + (event.getAdminNote().isEmpty() ? "" : " (" + event.getAdminNote() + ")"));
                    break;
                case RESCHEDULED:
                    lines.add("was rescheduled from " + u.getOldValue() + " to " + u.getNewValue());
                    break;
                case VENUE_CHANGED:
                    lines.add("moved from " + u.getOldValue() + " to " + u.getNewValue());
                    break;
                default:
                    lines.add("was updated (" + u.getNewValue().replace("Updated ", "") + ")");
            }
        }
        if (lines.isEmpty()) {
            return;
        }
        String message = "\"" + event.getTitle() + "\" " + String.join("; ", lines) + ".";
        NotificationType type = cancelled ? NotificationType.EVENT_CANCELLED : NotificationType.EVENT_UPDATE;
        Set<String> recipients = new LinkedHashSet<>(); // HashSet removes students who both saved and registered
        for (Registration r : registrations.findActiveByEvent(event.getEventId())) {
            recipients.add(r.getStudentId());
        }
        for (Bookmark b : bookmarks.findByEvent(event.getEventId())) {
            recipients.add(b.getStudentId());
        }
        List<String> ids = new ArrayList<>(recipients);
        sendToAll(ids, event.getEventId(), Collections.nCopies(ids.size(), message),
                Collections.nCopies(ids.size(), type));
    }

    /**
     * When an event is published, tell every active student that it is now open.
     * Students whose interests match the event get a personalised message instead.
     */
    private void notifyInterestedStudents(Event event) throws DataAccessException {
        String text = (event.getTitle() + " " + event.getCategory() + " " + event.getDescription()).toLowerCase();
        String when = " on " + DateTimeUtil.display(event.getDate()) + ".";
        List<String> ids = new ArrayList<>();
        List<String> messages = new ArrayList<>();
        List<NotificationType> types = new ArrayList<>();
        for (User u : users.findByRole(Role.STUDENT)) {
            Student s = (Student) u;
            if (!s.isActive()) {
                continue;
            }
            String matched = null;
            for (String interest : s.getInterests()) {
                if (!interest.isEmpty() && text.contains(interest)) {
                    matched = interest;
                    break;
                }
            }
            ids.add(s.getUserId());
            if (matched != null) {
                messages.add("New event matching your interest \"" + matched + "\": " + event.getTitle() + when);
                types.add(NotificationType.RECOMMENDATION);
            } else {
                messages.add("New event now open for registration: " + event.getTitle() + when);
                types.add(NotificationType.EVENT_UPDATE);
            }
        }
        sendToAll(ids, event.getEventId(), messages, types);
    }
}
