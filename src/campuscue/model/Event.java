package campuscue.model;

import campuscue.util.DateTimeUtil;
import campuscue.util.DateValidator;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;

/**
 * Abstract base of all events. Common attributes and rules live here; each
 * subclass adds its own fields and overrides {@link #displayDetails()}.
 * <p>
 * Business validation (dates in the future, deadline before start, ...) is done
 * by {@code EventService}; setters here only guard basic invariants.
 */
public abstract class Event {

    private final String eventId;
    private String title = "";
    private String description = "";
    private String category = "Other";
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private String venue = "";
    private int capacity = 1;
    private LocalDateTime registrationDeadline;
    private EventStatus status = EventStatus.PENDING;
    private String organiserId = "";
    private String adminNote = "";
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Event(String eventId) {
        if (eventId == null || eventId.trim().isEmpty()) {
            throw new IllegalArgumentException("eventId is required");
        }
        this.eventId = eventId;
    }

    /** Which concrete type this is (used for CSV and the factory). */
    public abstract EventType getEventType();

    /** Type-specific, human readable description (method overriding). */
    public abstract String displayDetails();

    /** Deep copy, used to remember the old values when an event is edited. */
    public Event copy() {
        return copyAs(eventId);
    }

    /** Deep copy under a different ID (used when a draft becomes a saved event). */
    public abstract Event copyAs(String newEventId);

    /** Lets subclasses copy the shared fields into a fresh instance. */
    protected <T extends Event> T copyBaseInto(T target) {
        target.setTitle(title);
        target.setDescription(description);
        target.setCategory(category);
        target.setDate(date);
        target.setStartTime(startTime);
        target.setEndTime(endTime);
        target.setVenue(venue);
        target.setCapacity(capacity);
        target.setRegistrationDeadline(registrationDeadline);
        target.setStatus(status);
        target.setOrganiserId(organiserId);
        target.setAdminNote(adminNote);
        target.setCreatedAt(createdAt);
        return target;
    }

    /** Shared part of {@link #displayDetails()} that subclasses extend. */
    protected String baseDetails() {
        StringBuilder sb = new StringBuilder();
        sb.append(title).append('\n');
        sb.append(getEventType().getDisplayName()).append(" • ").append(category).append('\n');
        sb.append("When: ").append(DateTimeUtil.display(date)).append(", ")
                .append(DateTimeUtil.format(startTime)).append(" – ").append(DateTimeUtil.format(endTime)).append('\n');
        sb.append("Venue: ").append(venue).append('\n');
        sb.append("Capacity: ").append(capacity).append('\n');
        sb.append("Register by: ").append(DateTimeUtil.display(registrationDeadline)).append('\n');
        return sb.toString();
    }

    // --- behaviour ---

    public LocalDateTime getStartDateTime() {
        return LocalDateTime.of(date, startTime);
    }

    public LocalDateTime getEndDateTime() {
        return LocalDateTime.of(date, endTime);
    }

    /** True while the event has not started yet. */
    public boolean isUpcoming(LocalDateTime now) {
        return getStartDateTime().isAfter(now);
    }

    /** True once the event has finished. */
    public boolean isOver(LocalDateTime now) {
        return !getEndDateTime().isAfter(now);
    }

    public boolean isFull(int activeRegistrations) {
        return activeRegistrations >= capacity;
    }

    public boolean isRegistrationOpen(LocalDateTime now) {
        return status == EventStatus.APPROVED
                && DateValidator.isOnOrBefore(now, registrationDeadline)
                && isUpcoming(now);
    }

    public boolean overlapsWith(Event other) {
        return other != null && DateValidator.overlaps(date, startTime, endTime,
                other.date, other.startTime, other.endTime);
    }

    // --- getters / setters ---

    public String getEventId() {
        return eventId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = clean(title);
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? "" : description.trim();
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = clean(category);
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = clean(venue);
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        if (capacity < 0) {
            throw new IllegalArgumentException("Capacity cannot be negative");
        }
        this.capacity = capacity;
    }

    public LocalDateTime getRegistrationDeadline() {
        return registrationDeadline;
    }

    public void setRegistrationDeadline(LocalDateTime registrationDeadline) {
        this.registrationDeadline = registrationDeadline;
    }

    public EventStatus getStatus() {
        return status;
    }

    public void setStatus(EventStatus status) {
        this.status = Objects.requireNonNull(status);
    }

    public String getOrganiserId() {
        return organiserId;
    }

    public void setOrganiserId(String organiserId) {
        this.organiserId = clean(organiserId);
    }

    /** Admin feedback, e.g. the rejection reason. */
    public String getAdminNote() {
        return adminNote;
    }

    public void setAdminNote(String adminNote) {
        this.adminNote = clean(adminNote);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt == null ? LocalDateTime.now() : createdAt;
    }

    protected static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Event)) {
            return false;
        }
        return eventId.equals(((Event) o).eventId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId);
    }

    @Override
    public String toString() {
        return title + " (" + DateTimeUtil.format(date) + ")";
    }
}
