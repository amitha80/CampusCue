package campuscue.service;

import campuscue.exceptions.NotFoundException;
import campuscue.model.Bookmark;
import campuscue.model.CalendarEntry;
import campuscue.model.DateRange;
import campuscue.model.Event;
import campuscue.model.EventConflict;
import campuscue.model.EventStatus;
import campuscue.model.Registration;
import campuscue.repository.BookmarkRepository;
import campuscue.repository.EventRepository;
import campuscue.repository.RegistrationRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Personal calendar (UC08, F09) and overlap detection (F13, blueprint 8.4). */
public class CalendarService {

    private final RegistrationRepository registrations;
    private final BookmarkRepository bookmarks;
    private final EventRepository events;

    public CalendarService(RegistrationRepository registrations, BookmarkRepository bookmarks,
                           EventRepository events) {
        this.registrations = registrations;
        this.bookmarks = bookmarks;
        this.events = events;
    }

    /** Registered and bookmarked events inside the range, sorted by start time. */
    public List<CalendarEntry> getCalendarEvents(String studentId, DateRange range) {
        Set<String> registered = new HashSet<>();
        for (Registration r : registrations.findActiveByStudent(studentId)) {
            registered.add(r.getEventId());
        }
        Set<String> saved = new HashSet<>();
        for (Bookmark b : bookmarks.findByStudent(studentId)) {
            saved.add(b.getEventId());
        }
        Map<String, CalendarEntry> entries = new LinkedHashMap<>();
        Set<String> all = new HashSet<>(registered);
        all.addAll(saved);
        for (String id : all) {
            events.findById(id).ifPresent(e -> {
                if (range == null || range.contains(e.getDate())) {
                    entries.put(id, new CalendarEntry(e, registered.contains(id), saved.contains(id)));
                }
            });
        }
        List<CalendarEntry> list = new ArrayList<>(entries.values());
        list.sort(Comparator.comparing(c -> c.getEvent().getStartDateTime()));
        return list;
    }

    /** All pairs of overlapping, non-cancelled registered events (T10). */
    public List<EventConflict> checkConflicts(String studentId) {
        List<Event> mine = activeRegisteredEvents(studentId);
        mine.sort(Comparator.comparing(Event::getStartDateTime));
        List<EventConflict> conflicts = new ArrayList<>();
        for (int i = 0; i < mine.size(); i++) {
            for (int j = i + 1; j < mine.size(); j++) {
                if (mine.get(i).overlapsWith(mine.get(j))) {
                    conflicts.add(new EventConflict(mine.get(i), mine.get(j)));
                }
            }
        }
        return conflicts;
    }

    /** Registered events that would clash with {@code eventId} – shown before registering. */
    public List<Event> findConflictsWith(String studentId, String eventId) throws NotFoundException {
        Event candidate = events.findById(eventId)
                .orElseThrow(() -> new NotFoundException("Event not found: " + eventId));
        List<Event> clashes = new ArrayList<>();
        for (Event e : activeRegisteredEvents(studentId)) {
            if (!e.getEventId().equals(eventId) && e.overlapsWith(candidate)) {
                clashes.add(e);
            }
        }
        return clashes;
    }

    private List<Event> activeRegisteredEvents(String studentId) {
        List<Event> list = new ArrayList<>();
        for (Registration r : registrations.findActiveByStudent(studentId)) {
            events.findById(r.getEventId())
                    .filter(e -> e.getStatus() != EventStatus.CANCELLED)
                    .ifPresent(list::add);
        }
        return list;
    }
}
