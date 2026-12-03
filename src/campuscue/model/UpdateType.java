package campuscue.model;

/** Kinds of change recorded in event_updates.csv. */
public enum UpdateType {
    SUBMITTED, RESUBMITTED, APPROVED, REJECTED, RESCHEDULED, VENUE_CHANGED,
    CAPACITY_CHANGED, DETAILS_CHANGED, CANCELLED;

    public static UpdateType fromString(String value) {
        return UpdateType.valueOf(value.trim().toUpperCase());
    }

    /** Changes that matter to students who registered or bookmarked the event. */
    public boolean affectsAttendees() {
        return this == RESCHEDULED || this == VENUE_CHANGED || this == DETAILS_CHANGED || this == CANCELLED;
    }
}
