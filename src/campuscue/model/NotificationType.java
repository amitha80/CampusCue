package campuscue.model;

public enum NotificationType {
    REMINDER("Reminder"),
    DEADLINE_ALERT("Deadline alert"),
    EVENT_UPDATE("Event update"),
    EVENT_CANCELLED("Event cancelled"),
    APPROVAL("Approval"),
    RECOMMENDATION("Recommendation"),
    SYSTEM("System");

    private final String displayName;

    NotificationType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static NotificationType fromString(String value) {
        return NotificationType.valueOf(value.trim().toUpperCase());
    }

    @Override
    public String toString() {
        return displayName;
    }
}
