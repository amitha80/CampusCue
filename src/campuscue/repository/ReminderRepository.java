package campuscue.repository;

import campuscue.model.Reminder;
import campuscue.model.ReminderStatus;
import campuscue.util.DateTimeUtil;
import campuscue.util.FileManager;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/** reminders.csv – custom reminders and whether they have fired. */
public class ReminderRepository extends CsvRepository<Reminder> {

    public static final String FILE = "reminders.csv";
    public static final String[] HEADER = {"reminderId", "studentId", "eventId", "reminderTime", "triggered", "status"};

    public ReminderRepository(FileManager fileManager) {
        super(fileManager, FILE, HEADER, "REM");
    }

    @Override
    protected String idOf(Reminder r) {
        return r.getReminderId();
    }

    @Override
    protected Reminder fromRecord(List<String> r) {
        return new Reminder(required(r.get(0), "reminderId"), required(r.get(1), "studentId"),
                required(r.get(2), "eventId"), DateTimeUtil.parseDateTime(r.get(3)), bool(r.get(4)),
                ReminderStatus.fromString(r.get(5)));
    }

    @Override
    protected List<String> toRecord(Reminder r) {
        return Arrays.asList(r.getReminderId(), r.getStudentId(), r.getEventId(),
                DateTimeUtil.format(r.getReminderTime()), String.valueOf(r.isTriggered()), r.getStatus().name());
    }

    public List<Reminder> findByStudent(String studentId) {
        return findWhere(r -> r.getStudentId().equals(studentId));
    }

    public List<Reminder> findPendingByStudent(String studentId) {
        return findWhere(r -> r.isPending() && r.getStudentId().equals(studentId));
    }

    public List<Reminder> findPendingByEvent(String eventId) {
        return findWhere(r -> r.isPending() && r.getEventId().equals(eventId));
    }

    public List<Reminder> findDue(String studentId, LocalDateTime now) {
        return findWhere(r -> r.getStudentId().equals(studentId) && r.isDue(now));
    }
}
