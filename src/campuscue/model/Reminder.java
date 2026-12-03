package campuscue.model;

import java.time.LocalDateTime;

/** A student's custom reminder for an event. */
public class Reminder {

    private final String reminderId;
    private final String studentId;
    private final String eventId;
    private final LocalDateTime reminderTime;
    private boolean triggered;
    private ReminderStatus status;

    public Reminder(String reminderId, String studentId, String eventId, LocalDateTime reminderTime,
                    boolean triggered, ReminderStatus status) {
        this.reminderId = reminderId;
        this.studentId = studentId;
        this.eventId = eventId;
        this.reminderTime = reminderTime;
        this.triggered = triggered;
        this.status = status;
    }

    /** Active and not yet fired. */
    public boolean isPending() {
        return status == ReminderStatus.ACTIVE && !triggered;
    }

    public boolean isDue(LocalDateTime now) {
        return isPending() && !reminderTime.isAfter(now);
    }

    public void markTriggered() {
        this.triggered = true;
    }

    public void cancel() {
        this.status = ReminderStatus.CANCELLED;
    }

    public String getReminderId() {
        return reminderId;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getEventId() {
        return eventId;
    }

    public LocalDateTime getReminderTime() {
        return reminderTime;
    }

    public boolean isTriggered() {
        return triggered;
    }

    public ReminderStatus getStatus() {
        return status;
    }
}
