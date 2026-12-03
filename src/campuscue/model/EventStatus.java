package campuscue.model;

/** Life cycle of an event: PENDING -> APPROVED / REJECTED, APPROVED -> CANCELLED. */
public enum EventStatus {
    PENDING, APPROVED, REJECTED, CANCELLED;

    public static EventStatus fromString(String value) {
        return EventStatus.valueOf(value.trim().toUpperCase());
    }
}
