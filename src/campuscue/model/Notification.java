package campuscue.model;

import java.time.LocalDateTime;

/**
 * An in-app message for any user (students, club representatives and admins
 * all receive notifications). {@code eventId} may be empty for system messages.
 */
public class Notification {

    private final String notificationId;
    private final String userId;
    private final String eventId;
    private final String message;
    private final LocalDateTime timestamp;
    private boolean read;
    private final NotificationType type;

    public Notification(String notificationId, String userId, String eventId, String message,
                        LocalDateTime timestamp, boolean read, NotificationType type) {
        this.notificationId = notificationId;
        this.userId = userId;
        this.eventId = eventId == null ? "" : eventId;
        this.message = message;
        this.timestamp = timestamp;
        this.read = read;
        this.type = type;
    }

    public void markRead() {
        this.read = true;
    }

    public String getNotificationId() {
        return notificationId;
    }

    public String getUserId() {
        return userId;
    }

    public String getEventId() {
        return eventId;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public boolean isRead() {
        return read;
    }

    public NotificationType getType() {
        return type;
    }
}
