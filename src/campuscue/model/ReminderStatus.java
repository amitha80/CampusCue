package campuscue.model;

public enum ReminderStatus {
    ACTIVE, CANCELLED;

    public static ReminderStatus fromString(String value) {
        return ReminderStatus.valueOf(value.trim().toUpperCase());
    }
}
