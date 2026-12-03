package campuscue.model;

import java.time.LocalDateTime;

/** One row of an event's change history (event_updates.csv). */
public class EventUpdate {

    private final String updateId;
    private final String eventId;
    private final UpdateType updateType;
    private final String oldValue;
    private final String newValue;
    private final LocalDateTime updatedAt;
    private final String updatedBy;

    public EventUpdate(String updateId, String eventId, UpdateType updateType, String oldValue,
                       String newValue, LocalDateTime updatedAt, String updatedBy) {
        this.updateId = updateId;
        this.eventId = eventId;
        this.updateType = updateType;
        this.oldValue = oldValue == null ? "" : oldValue;
        this.newValue = newValue == null ? "" : newValue;
        this.updatedAt = updatedAt;
        this.updatedBy = updatedBy == null ? "" : updatedBy;
    }

    public String getUpdateId() {
        return updateId;
    }

    public String getEventId() {
        return eventId;
    }

    public UpdateType getUpdateType() {
        return updateType;
    }

    public String getOldValue() {
        return oldValue;
    }

    public String getNewValue() {
        return newValue;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }
}
