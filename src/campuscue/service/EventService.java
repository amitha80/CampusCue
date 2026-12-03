package campuscue.service;

import campuscue.exceptions.AuthorizationException;
import campuscue.exceptions.CampusCueException;
import campuscue.exceptions.DataAccessException;
import campuscue.exceptions.InvalidEventException;
import campuscue.exceptions.NotFoundException;
import campuscue.interfaces.NotificationListener;
import campuscue.model.ClubEvent;
import campuscue.model.Conference;
import campuscue.model.Event;
import campuscue.model.EventCategories;
import campuscue.model.EventChange;
import campuscue.model.EventFactory;
import campuscue.model.EventStatus;
import campuscue.model.EventType;
import campuscue.model.EventUpdate;
import campuscue.model.SearchCriteria;
import campuscue.model.UpdateType;
import campuscue.model.User;
import campuscue.model.Workshop;
import campuscue.repository.EventRepository;
import campuscue.repository.EventUpdateRepository;
import campuscue.repository.RegistrationRepository;
import campuscue.util.DateTimeUtil;
import campuscue.util.DateValidator;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Event life cycle: create, edit, approve, reject, cancel and search
 * (UC02, UC09–UC12). Acts as the <b>subject</b> of the Observer pattern:
 * every change is published to registered {@link NotificationListener}s.
 */
public class EventService {

    private static final Logger LOG = Logger.getLogger(EventService.class.getName());
    private static final int MAX_CAPACITY = 10_000;

    private final EventRepository events;
    private final EventUpdateRepository updates;
    private final RegistrationRepository registrations;
    private final UserService userService;
    private final EventAccessPolicy access;
    private final Clock clock;
    private final List<NotificationListener> listeners = new CopyOnWriteArrayList<>();

    public EventService(EventRepository events, EventUpdateRepository updates,
                        RegistrationRepository registrations, UserService userService,
                        EventAccessPolicy access, Clock clock) {
        this.events = events;
        this.updates = updates;
        this.registrations = registrations;
        this.userService = userService;
        this.access = access;
        this.clock = clock;
    }

    /** True if the user may edit/cancel the event and see its registrants (own club or admin). */
    public boolean canManage(User actor, Event event) {
        return access.canManage(actor, event);
    }

    public void addListener(NotificationListener listener) {
        listeners.add(listener);
    }

    public void removeListener(NotificationListener listener) {
        listeners.remove(listener);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    /** A blank event of the chosen type for the submission form (not saved). */
    public Event newDraft(EventType type) {
        return EventFactory.create(type, "DRAFT");
    }

    // --------------------------------------------------------------- commands

    /**
     * UC09. Club representatives' events start as PENDING. Events created by an
     * administrator are published (APPROVED) immediately.
     */
    public Event createEvent(User actor, Event draft) throws CampusCueException {
        Guard.requireUser(actor);
        if (!actor.canSubmitEvents()) {
            throw new AuthorizationException("Only club representatives and administrators can submit events.");
        }
        validate(draft, null);
        Event event = draft.copyAs(events.nextId());
        event.setOrganiserId(actor.getUserId());
        event.setAdminNote("");
        event.setCreatedAt(now());
        event.setStatus(actor.canApproveEvents() ? EventStatus.APPROVED : EventStatus.PENDING);
        events.save(event);

        List<EventUpdate> changes = new ArrayList<>();
        changes.add(update(event, UpdateType.SUBMITTED, "", event.getStatus().name(), actor));
        if (event.getStatus() == EventStatus.APPROVED) {
            changes.add(update(event, UpdateType.APPROVED, EventStatus.PENDING.name(),
                    EventStatus.APPROVED.name(), actor));
        }
        recordAndPublish(event, changes, actor);
        return event;
    }

    /**
     * UC10/UC12. Policy:
     * <ul>
     *   <li>Representatives may edit only their own events; admins any event.</li>
     *   <li>Edits to a REJECTED event by its representative resubmit it (back to PENDING).</li>
     *   <li>Edits to an APPROVED event stay live; registered/bookmarked students are
     *       notified of reschedules, venue and detail changes.</li>
     *   <li>Cancelled and finished events cannot be edited; the type cannot change.</li>
     * </ul>
     */
    public Event updateEvent(User actor, Event edited) throws CampusCueException {
        Guard.requireUser(actor);
        Event existing = events.findById(edited.getEventId())
                .orElseThrow(() -> new NotFoundException("Event not found: " + edited.getEventId()));
        access.requireManage(actor, existing, "You can only edit your own club's events.");
        if (existing.getStatus() == EventStatus.CANCELLED) {
            throw new InvalidEventException("Cancelled events cannot be edited.");
        }
        if (existing.isOver(now())) {
            throw new InvalidEventException("Past events cannot be edited.");
        }
        if (edited.getEventType() != existing.getEventType()) {
            throw new InvalidEventException("The event type cannot be changed after submission.");
        }
        validate(edited, existing);
        int active = registrations.countActive(existing.getEventId());
        if (edited.getCapacity() < active) {
            throw new InvalidEventException("Capacity cannot be lower than the " + active
                    + " students already registered.");
        }

        Event updated = edited.copy();
        updated.setStatus(existing.getStatus());
        updated.setOrganiserId(existing.getOrganiserId());
        updated.setCreatedAt(existing.getCreatedAt());
        updated.setAdminNote(existing.getAdminNote());

        List<EventUpdate> changes = diff(existing, updated, actor);
        if (changes.isEmpty()) {
            return existing;
        }
        if (existing.getStatus() == EventStatus.REJECTED && !actor.canApproveEvents()) {
            updated.setStatus(EventStatus.PENDING);
            updated.setAdminNote("");
            changes.add(update(updated, UpdateType.RESUBMITTED, EventStatus.REJECTED.name(),
                    EventStatus.PENDING.name(), actor));
        }
        events.save(updated);
        recordAndPublish(updated, changes, actor);
        return updated;
    }

    /** UC11 – approve a pending submission so students can see it. */
    public Event approveEvent(User actor, String eventId) throws CampusCueException {
        Guard.requireApprover(actor);
        Event event = getOrThrow(eventId);
        if (event.getStatus() != EventStatus.PENDING) {
            throw new InvalidEventException("Only pending events can be approved (current status: "
                    + event.getStatus() + ").");
        }
        if (!event.isUpcoming(now())) {
            throw new InvalidEventException("This event has already started and can no longer be approved.");
        }
        changeStatus(event, EventStatus.APPROVED, "", UpdateType.APPROVED, actor);
        return event;
    }

    /** UC11 – reject a pending submission, keeping the record and the reason for the organiser. */
    public Event rejectEvent(User actor, String eventId, String reason) throws CampusCueException {
        Guard.requireApprover(actor);
        Event event = getOrThrow(eventId);
        if (event.getStatus() != EventStatus.PENDING) {
            throw new InvalidEventException("Only pending events can be rejected.");
        }
        if (reason == null || reason.trim().isEmpty()) {
            throw new InvalidEventException("Please give a reason so the organiser can fix the submission.");
        }
        changeStatus(event, EventStatus.REJECTED, reason.trim(), UpdateType.REJECTED, actor);
        return event;
    }

    /** Cancel an event (organiser or admin). Status is kept, not deleted (rule 6.2). */
    public Event cancelEvent(User actor, String eventId, String reason) throws CampusCueException {
        Guard.requireUser(actor);
        Event event = getOrThrow(eventId);
        access.requireManage(actor, event, "You can only cancel your own club's events.");
        if (event.getStatus() == EventStatus.CANCELLED || event.getStatus() == EventStatus.REJECTED) {
            throw new InvalidEventException("This event is already " + event.getStatus().name().toLowerCase() + ".");
        }
        if (event.isOver(now())) {
            throw new InvalidEventException("Past events cannot be cancelled.");
        }
        String note = reason == null ? "" : reason.trim();
        changeStatus(event, EventStatus.CANCELLED, note, UpdateType.CANCELLED, actor);
        return event;
    }

    private void changeStatus(Event event, EventStatus newStatus, String note, UpdateType type, User actor)
            throws DataAccessException {
        EventStatus old = event.getStatus();
        String oldNote = event.getAdminNote();
        event.setStatus(newStatus);
        event.setAdminNote(note);
        try {
            events.save(event);
        } catch (DataAccessException e) {
            event.setStatus(old);
            event.setAdminNote(oldNote);
            throw e;
        }
        String newValue = note.isEmpty() ? newStatus.name() : newStatus.name() + ": " + note;
        List<EventUpdate> changes = new ArrayList<>();
        changes.add(update(event, type, old.name(), newValue, actor));
        recordAndPublish(event, changes, actor);
    }

    // ---------------------------------------------------------------- queries

    public Optional<Event> findById(String eventId) {
        return events.findById(eventId);
    }

    public Event getOrThrow(String eventId) throws NotFoundException {
        return events.findById(eventId).orElseThrow(() -> new NotFoundException("Event not found: " + eventId));
    }

    /**
     * UC02 / F06 – the public catalogue: only APPROVED events that have not
     * started, filtered by keyword, category, type, organiser and date range.
     */
    public List<Event> searchEvents(SearchCriteria c) {
        LocalDateTime now = now();
        String keyword = c.getKeyword() == null ? "" : c.getKeyword().trim().toLowerCase();
        return events.findWhere(e -> e.getStatus() == EventStatus.APPROVED && e.isUpcoming(now)).stream()
                .filter(e -> keyword.isEmpty() || matchesKeyword(e, keyword))
                .filter(e -> isBlank(c.getCategory()) || e.getCategory().equalsIgnoreCase(c.getCategory()))
                .filter(e -> c.getEventType() == null || e.getEventType() == c.getEventType())
                .filter(e -> isBlank(c.getOrganiser()) || getOrganiserName(e).equalsIgnoreCase(c.getOrganiser()))
                .filter(e -> c.getFromDate() == null || !e.getDate().isBefore(c.getFromDate()))
                .filter(e -> c.getToDate() == null || !e.getDate().isAfter(c.getToDate()))
                .sorted(Comparator.comparing(Event::getStartDateTime))
                .collect(Collectors.toList());
    }

    public List<Event> getPublicEvents() {
        return searchEvents(new SearchCriteria());
    }

    private boolean matchesKeyword(Event e, String keyword) {
        String haystack = (e.getTitle() + " " + e.getDescription() + " " + e.getVenue() + " " + e.getCategory()
                + " " + getOrganiserName(e) + " " + e.displayDetails()).toLowerCase();
        for (String word : keyword.split("\\s+")) {
            if (!haystack.contains(word)) {
                return false;
            }
        }
        return true;
    }

    /** Club representative: every event of their own club. Admin: every event. */
    public List<Event> getManagedEvents(User actor) throws AuthorizationException {
        Guard.requireUser(actor);
        if (!actor.canSubmitEvents()) {
            throw new AuthorizationException("Students do not manage events.");
        }
        List<Event> list = actor.canApproveEvents()
                ? events.findAll()
                : events.findWhere(e -> access.canManage(actor, e));
        list.sort(Comparator.comparing(Event::getStartDateTime).reversed());
        return list;
    }

    public List<Event> getPendingEvents(User actor) throws AuthorizationException {
        Guard.requireApprover(actor);
        List<Event> list = events.findByStatus(EventStatus.PENDING);
        list.sort(Comparator.comparing(Event::getCreatedAt));
        return list;
    }

    public List<Event> getAllEvents(User actor) throws AuthorizationException {
        Guard.requireApprover(actor);
        List<Event> list = events.findAll();
        list.sort(Comparator.comparing(Event::getStartDateTime).reversed());
        return list;
    }

    public List<EventUpdate> getHistory(String eventId) {
        return updates.findByEvent(eventId);
    }

    public String getOrganiserName(Event event) {
        return userService.organiserName(event.getOrganiserId());
    }

    /** Distinct organiser names of public events, for the club filter. */
    public List<String> getOrganiserNames() {
        TreeSet<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Event e : getPublicEvents()) {
            names.add(getOrganiserName(e));
        }
        return new ArrayList<>(names);
    }

    // ------------------------------------------------------------- validation

    /**
     * Validates required fields, time ordering, capacity and deadline (T14).
     * {@code existing} is null for new events; for edits, "must be in the
     * future" is only enforced on the fields that actually changed.
     */
    public void validate(Event e, Event existing) throws InvalidEventException {
        LocalDateTime now = now();
        if (isBlank(e.getTitle())) {
            throw new InvalidEventException("Title is required.");
        }
        if (e.getTitle().length() > 100) {
            throw new InvalidEventException("Title must be 100 characters or fewer.");
        }
        if (e.getDescription().length() > 2000) {
            throw new InvalidEventException("Description must be 2000 characters or fewer.");
        }
        if (!EventCategories.isValid(e.getCategory())) {
            throw new InvalidEventException("Please choose a valid category.");
        }
        if (e.getDate() == null || e.getStartTime() == null || e.getEndTime() == null) {
            throw new InvalidEventException("Date, start time and end time are required.");
        }
        if (!DateValidator.isEndAfterStart(e.getStartTime(), e.getEndTime())) {
            throw new InvalidEventException("End time must be after the start time.");
        }
        if (isBlank(e.getVenue())) {
            throw new InvalidEventException("Venue is required.");
        }
        if (e.getCapacity() < 1 || e.getCapacity() > MAX_CAPACITY) {
            throw new InvalidEventException("Capacity must be between 1 and " + MAX_CAPACITY + ".");
        }
        if (e.getRegistrationDeadline() == null) {
            throw new InvalidEventException("Registration deadline is required.");
        }
        if (!DateValidator.isDeadlineValid(e.getRegistrationDeadline(), e.getStartDateTime())) {
            throw new InvalidEventException("The registration deadline must be on or before the event start.");
        }
        boolean scheduleChanged = existing == null
                || !e.getStartDateTime().equals(existing.getStartDateTime())
                || !e.getEndDateTime().equals(existing.getEndDateTime());
        if (scheduleChanged && !DateValidator.isInFuture(e.getStartDateTime(), now)) {
            throw new InvalidEventException("The event must start in the future.");
        }
        boolean deadlineChanged = existing == null
                || !e.getRegistrationDeadline().equals(existing.getRegistrationDeadline());
        if (deadlineChanged && !DateValidator.isInFuture(e.getRegistrationDeadline(), now)) {
            throw new InvalidEventException("The registration deadline must be in the future.");
        }
        if (e instanceof Workshop && isBlank(((Workshop) e).getInstructor())) {
            throw new InvalidEventException("Workshops need an instructor.");
        }
        if (e instanceof Conference && isBlank(((Conference) e).getSpeaker())) {
            throw new InvalidEventException("Conferences need a speaker.");
        }
        if (e instanceof ClubEvent && isBlank(((ClubEvent) e).getClubName())) {
            throw new InvalidEventException("Club events need a club name.");
        }
    }

    // ---------------------------------------------------------------- helpers

    private List<EventUpdate> diff(Event before, Event after, User actor) {
        List<EventUpdate> list = new ArrayList<>();
        if (!before.getStartDateTime().equals(after.getStartDateTime())
                || !before.getEndDateTime().equals(after.getEndDateTime())) {
            list.add(update(after, UpdateType.RESCHEDULED, schedule(before), schedule(after), actor));
        }
        if (!before.getVenue().equals(after.getVenue())) {
            list.add(update(after, UpdateType.VENUE_CHANGED, before.getVenue(), after.getVenue(), actor));
        }
        if (before.getCapacity() != after.getCapacity()) {
            list.add(update(after, UpdateType.CAPACITY_CHANGED, String.valueOf(before.getCapacity()),
                    String.valueOf(after.getCapacity()), actor));
        }
        List<String> changedFields = new ArrayList<>();
        if (!before.getTitle().equals(after.getTitle())) {
            changedFields.add("title");
        }
        if (!before.getDescription().equals(after.getDescription())) {
            changedFields.add("description");
        }
        if (!before.getCategory().equals(after.getCategory())) {
            changedFields.add("category");
        }
        if (!Objects.equals(before.getRegistrationDeadline(), after.getRegistrationDeadline())) {
            changedFields.add("registration deadline");
        }
        if (!extras(before).equals(extras(after))) {
            changedFields.add(after.getEventType().getDisplayName().toLowerCase() + " details");
        }
        if (!changedFields.isEmpty()) {
            list.add(update(after, UpdateType.DETAILS_CHANGED, before.getTitle(),
                    "Updated " + String.join(", ", changedFields), actor));
        }
        return list;
    }

    private static String extras(Event e) {
        if (e instanceof Workshop) {
            return ((Workshop) e).getInstructor() + "|" + ((Workshop) e).getDuration();
        }
        if (e instanceof Conference) {
            return ((Conference) e).getSpeaker() + "|" + ((Conference) e).getConferenceType();
        }
        if (e instanceof ClubEvent) {
            return ((ClubEvent) e).getClubName() + "|" + ((ClubEvent) e).getActivityType();
        }
        return "";
    }

    private static String schedule(Event e) {
        return DateTimeUtil.format(e.getDate()) + " " + DateTimeUtil.format(e.getStartTime()) + "-"
                + DateTimeUtil.format(e.getEndTime());
    }

    private EventUpdate update(Event e, UpdateType type, String oldValue, String newValue, User actor) {
        return new EventUpdate(updates.nextId(), e.getEventId(), type, oldValue, newValue, now(),
                actor == null ? "" : actor.getUserId());
    }

    /**
     * Writes the audit trail and notifies observers. The event itself is
     * already saved; a failure here is logged rather than reported as a failed
     * operation, because the user's action did succeed.
     */
    private void recordAndPublish(Event event, List<EventUpdate> changes, User actor) {
        try {
            updates.saveAll(changes);
        } catch (DataAccessException e) {
            LOG.log(Level.WARNING, "Could not write event history for " + event.getEventId(), e);
        }
        EventChange change = new EventChange(event, changes, actor);
        for (NotificationListener listener : listeners) {
            try {
                listener.onEventChanged(change);
            } catch (RuntimeException ex) {
                LOG.log(Level.WARNING, "Listener failed for " + event.getEventId(), ex);
            }
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
