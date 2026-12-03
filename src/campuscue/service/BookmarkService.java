package campuscue.service;

import campuscue.exceptions.CampusCueException;
import campuscue.exceptions.DuplicateBookmarkException;
import campuscue.exceptions.NotFoundException;
import campuscue.exceptions.ValidationException;
import campuscue.model.Bookmark;
import campuscue.model.Event;
import campuscue.model.EventStatus;
import campuscue.model.Student;
import campuscue.model.User;
import campuscue.repository.BookmarkRepository;
import campuscue.repository.EventRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Saving and removing events (UC04, F07). */
public class BookmarkService {

    private final BookmarkRepository bookmarks;
    private final EventRepository events;
    private final Clock clock;

    public BookmarkService(BookmarkRepository bookmarks, EventRepository events, Clock clock) {
        this.bookmarks = bookmarks;
        this.events = events;
        this.clock = clock;
    }

    public synchronized Bookmark addBookmark(User actor, String eventId) throws CampusCueException {
        Student s = Guard.requireStudent(actor);
        Event event = events.findById(eventId)
                .orElseThrow(() -> new NotFoundException("Event not found: " + eventId));
        if (event.getStatus() != EventStatus.APPROVED || !event.isUpcoming(LocalDateTime.now(clock))) {
            throw new ValidationException("Only approved, upcoming events can be saved.");
        }
        if (bookmarks.find(s.getUserId(), eventId).isPresent()) {
            throw new DuplicateBookmarkException("This event is already in your saved events.");
        }
        Bookmark b = new Bookmark(bookmarks.nextId(), s.getUserId(), eventId, LocalDateTime.now(clock));
        return bookmarks.save(b);
    }

    public synchronized void removeBookmark(User actor, String eventId) throws CampusCueException {
        Student s = Guard.requireStudent(actor);
        Bookmark b = bookmarks.find(s.getUserId(), eventId)
                .orElseThrow(() -> new NotFoundException("This event is not in your saved events."));
        bookmarks.delete(b.getBookmarkId());
    }

    public boolean isBookmarked(String studentId, String eventId) {
        return bookmarks.find(studentId, eventId).isPresent();
    }

    public List<Event> getBookmarkedEvents(String studentId) {
        List<Event> list = new ArrayList<>();
        for (Bookmark b : bookmarks.findByStudent(studentId)) {
            events.findById(b.getEventId()).ifPresent(list::add);
        }
        list.sort(Comparator.comparing(Event::getStartDateTime));
        return list;
    }
}
