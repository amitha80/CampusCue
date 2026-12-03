package campuscue.service;

import campuscue.exceptions.AuthorizationException;
import campuscue.exceptions.CampusCueException;
import campuscue.exceptions.DuplicateRegistrationException;
import campuscue.exceptions.EventFullException;
import campuscue.exceptions.NotFoundException;
import campuscue.exceptions.RegistrationClosedException;
import campuscue.model.Event;
import campuscue.model.EventStatus;
import campuscue.model.Registration;
import campuscue.model.RegistrationStatus;
import campuscue.model.Student;
import campuscue.model.User;
import campuscue.repository.EventRepository;
import campuscue.repository.RegistrationRepository;
import campuscue.repository.UserRepository;
import campuscue.util.DateValidator;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Registration rules (UC05, UC06, blueprint 8.5): status, deadline,
 * duplicates and capacity. {@link #register} is synchronized so two clicks
 * (or threads) can never oversell the last seat.
 */
public class RegistrationService {

    private final RegistrationRepository registrations;
    private final EventRepository events;
    private final UserRepository users;
    private final EventAccessPolicy access;
    private final Clock clock;

    public RegistrationService(RegistrationRepository registrations, EventRepository events,
                               UserRepository users, EventAccessPolicy access, Clock clock) {
        this.registrations = registrations;
        this.events = events;
        this.users = users;
        this.access = access;
        this.clock = clock;
    }

    /** UC05 – follows the validation order of blueprint section 8.5. */
    public synchronized Registration register(User actor, String eventId) throws CampusCueException {
        Student student = Guard.requireStudent(actor);
        LocalDateTime now = LocalDateTime.now(clock);

        // 1. load event
        Event event = events.findById(eventId)
                .orElseThrow(() -> new NotFoundException("Event not found: " + eventId));
        // 2. status
        if (event.getStatus() == EventStatus.CANCELLED) {
            throw new RegistrationClosedException("This event has been cancelled.");
        }
        if (event.getStatus() != EventStatus.APPROVED) {
            throw new RegistrationClosedException("This event is not open for registration.");
        }
        if (!event.isUpcoming(now)) {
            throw new RegistrationClosedException("This event has already started.");
        }
        // 3. deadline (registration allowed up to and including the deadline)
        if (!DateValidator.isOnOrBefore(now, event.getRegistrationDeadline())) {
            throw new RegistrationClosedException("The registration deadline for this event has passed.");
        }
        // 4. duplicate
        if (registrations.findActive(student.getUserId(), eventId).isPresent()) {
            throw new DuplicateRegistrationException("You are already registered for this event.");
        }
        // 5. capacity – only active registrations count
        if (event.isFull(registrations.countActive(eventId))) {
            throw new EventFullException("Sorry, this event is full.");
        }
        // 6. persist (a DataAccessException propagates, so the GUI never shows false success)
        Registration reg = new Registration(registrations.nextId(), student.getUserId(), eventId,
                RegistrationStatus.REGISTERED, now);
        return registrations.save(reg);
    }

    /** UC06 – cancels the active registration and releases the seat (T18). */
    public synchronized Registration cancel(User actor, String eventId) throws CampusCueException {
        Student student = Guard.requireStudent(actor);
        Registration reg = registrations.findActive(student.getUserId(), eventId)
                .orElseThrow(() -> new NotFoundException("You are not registered for this event."));
        Event event = events.findById(eventId).orElse(null);
        if (event != null && event.getStatus() != EventStatus.CANCELLED && !event.isUpcoming(LocalDateTime.now(clock))) {
            throw new RegistrationClosedException("This event has already started; the registration cannot be cancelled.");
        }
        reg.cancel();
        return registrations.save(reg); // on write failure the repository reloads, restoring REGISTERED
    }

    /** Seats still available (contract {@code checkAvailability(eventId)}). */
    public int checkAvailability(String eventId) throws NotFoundException {
        Event event = events.findById(eventId)
                .orElseThrow(() -> new NotFoundException("Event not found: " + eventId));
        return Math.max(0, event.getCapacity() - registrations.countActive(eventId));
    }

    public int countActive(String eventId) {
        return registrations.countActive(eventId);
    }

    public Map<String, Integer> getRegistrationCounts() {
        return registrations.countActiveByEvent();
    }

    public boolean isRegistered(String studentId, String eventId) {
        return registrations.findActive(studentId, eventId).isPresent();
    }

    /** All registrations of the student, newest first (registration history). */
    public List<Registration> getRegistrationHistory(User actor) throws AuthorizationException {
        Student s = Guard.requireStudent(actor);
        List<Registration> list = registrations.findByStudent(s.getUserId());
        list.sort(Comparator.comparing(Registration::getRegisteredAt).reversed());
        return list;
    }

    public List<Event> getRegisteredEvents(String studentId) {
        List<Event> list = new ArrayList<>();
        for (Registration r : registrations.findActiveByStudent(studentId)) {
            events.findById(r.getEventId()).ifPresent(list::add);
        }
        list.sort(Comparator.comparing(Event::getStartDateTime));
        return list;
    }

    /** Students registered for an event: visible only to the organising club's reps and admins. */
    public List<User> getRegistrants(User actor, String eventId) throws CampusCueException {
        Guard.requireUser(actor);
        Event event = events.findById(eventId)
                .orElseThrow(() -> new NotFoundException("Event not found: " + eventId));
        access.requireManage(actor, event,
                "Only the organising club's representatives or an administrator can view registrants.");
        List<User> list = new ArrayList<>();
        for (Registration r : registrations.findActiveByEvent(eventId)) {
            users.findById(r.getStudentId()).ifPresent(list::add);
        }
        return list;
    }
}
