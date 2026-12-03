package campuscue.model;

import java.time.LocalDateTime;

/** A saved (bookmarked) event: the many-to-many link between Student and Event. */
public class Bookmark {

    private final String bookmarkId;
    private final String studentId;
    private final String eventId;
    private final LocalDateTime bookmarkedAt;

    public Bookmark(String bookmarkId, String studentId, String eventId, LocalDateTime bookmarkedAt) {
        this.bookmarkId = bookmarkId;
        this.studentId = studentId;
        this.eventId = eventId;
        this.bookmarkedAt = bookmarkedAt;
    }

    public String getBookmarkId() {
        return bookmarkId;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getEventId() {
        return eventId;
    }

    public LocalDateTime getBookmarkedAt() {
        return bookmarkedAt;
    }
}
