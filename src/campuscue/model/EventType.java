package campuscue.model;

/** Concrete event subclasses, used by {@link EventFactory}. */
public enum EventType {
    WORKSHOP("Workshop"),
    CONFERENCE("Conference"),
    CLUB_EVENT("Club Event");

    private final String displayName;

    EventType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static EventType fromString(String value) {
        return EventType.valueOf(value.trim().toUpperCase());
    }

    @Override
    public String toString() {
        return displayName;
    }
}
