package campuscue.repository;

import campuscue.model.Notification;
import campuscue.model.NotificationType;
import campuscue.util.DateTimeUtil;
import campuscue.util.FileManager;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** notifications.csv – in-app messages for every user. */
public class NotificationRepository extends CsvRepository<Notification> {

    public static final String FILE = "notifications.csv";
    public static final String[] HEADER = {
            "notificationId", "userId", "eventId", "message", "timestamp", "isRead", "notificationType"
    };

    public NotificationRepository(FileManager fileManager) {
        super(fileManager, FILE, HEADER, "NTF");
    }

    @Override
    protected String idOf(Notification n) {
        return n.getNotificationId();
    }

    @Override
    protected Notification fromRecord(List<String> r) {
        return new Notification(required(r.get(0), "notificationId"), required(r.get(1), "userId"), r.get(2),
                r.get(3), DateTimeUtil.parseDateTime(r.get(4)), bool(r.get(5)), NotificationType.fromString(r.get(6)));
    }

    @Override
    protected List<String> toRecord(Notification n) {
        return Arrays.asList(n.getNotificationId(), n.getUserId(), n.getEventId(), n.getMessage(),
                DateTimeUtil.format(n.getTimestamp()), String.valueOf(n.isRead()), n.getType().name());
    }

    /** Newest first. */
    public List<Notification> findByUser(String userId) {
        List<Notification> list = findWhere(n -> n.getUserId().equals(userId));
        list.sort(Comparator.comparing(Notification::getTimestamp).reversed()
                .thenComparing(Notification::getNotificationId, Comparator.reverseOrder()));
        return list;
    }

    public boolean exists(String userId, String eventId, NotificationType type) {
        return !findWhere(n -> n.getUserId().equals(userId) && n.getEventId().equals(eventId)
                && n.getType() == type).isEmpty();
    }
}
