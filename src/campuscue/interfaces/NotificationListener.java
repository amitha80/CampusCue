package campuscue.interfaces;

import campuscue.model.EventChange;

/**
 * Observer interface (blueprint 5.7). {@code EventService} is the subject;
 * {@code NotificationService} and {@code ReminderService} subscribe, so
 * event changes are decoupled from notification creation.
 */
public interface NotificationListener {

    void onEventChanged(EventChange change);
}
