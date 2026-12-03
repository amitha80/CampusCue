package campuscue.interfaces;

import campuscue.exceptions.CampusCueException;
import campuscue.model.Reminder;
import campuscue.model.User;

import java.util.List;

/**
 * Reminder behaviour separated from its implementation (blueprint 5.7).
 * The GUI depends on this interface, not on the scheduler-based class.
 */
public interface ReminderServiceInterface {

    /** Schedules an already-persisted reminder to fire while the app is open. */
    void scheduleReminder(Reminder reminder);

    /** Cancels a reminder owned by the actor and removes it from the scheduler. */
    void cancelReminder(User actor, String reminderId) throws CampusCueException;

    /**
     * Reloads a student's active reminders after login: future ones are
     * rescheduled, overdue ones are fired immediately and returned.
     */
    List<Reminder> loadReminders(String studentId) throws CampusCueException;
}
