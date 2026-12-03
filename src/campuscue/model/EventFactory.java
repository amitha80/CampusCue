package campuscue.model;

/**
 * Factory Method (blueprint 5.7): the only place that decides which concrete
 * {@link Event} subclass to instantiate for an {@link EventType}.
 */
public final class EventFactory {

    private EventFactory() {
    }

    public static Event create(EventType type, String eventId) {
        switch (type) {
            case WORKSHOP:
                return new Workshop(eventId);
            case CONFERENCE:
                return new Conference(eventId);
            case CLUB_EVENT:
                return new ClubEvent(eventId);
            default:
                throw new IllegalArgumentException("Unknown event type: " + type);
        }
    }

    public static Event create(String typeName, String eventId) {
        return create(EventType.fromString(typeName), eventId);
    }
}
