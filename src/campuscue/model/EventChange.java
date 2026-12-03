package campuscue.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Payload delivered to every {@code NotificationListener} (Observer pattern)
 * when an event is submitted, approved, rejected, edited or cancelled.
 */
public class EventChange {

    private final Event event;
    private final List<EventUpdate> updates;
    private final User actor;

    public EventChange(Event event, List<EventUpdate> updates, User actor) {
        this.event = event;
        this.updates = Collections.unmodifiableList(new ArrayList<>(updates));
        this.actor = actor;
    }

    public Event getEvent() {
        return event;
    }

    public List<EventUpdate> getUpdates() {
        return updates;
    }

    public User getActor() {
        return actor;
    }

    public boolean has(UpdateType type) {
        for (EventUpdate u : updates) {
            if (u.getUpdateType() == type) {
                return true;
            }
        }
        return false;
    }
}
