package campuscue.gui;

import campuscue.app.AppController;
import campuscue.model.Student;

/** Student role dashboard: home, explore, calendar, registrations, saved, reminders, notifications. */
public class StudentDashboard extends BaseDashboard {

    public StudentDashboard(AppController controller, Student student) {
        super(controller, student);
        addSection("Home", new StudentHomePanel(ctx, student, () -> showSection("Explore events")));
        addSection("Explore events", new EventBrowserPanel(ctx, student));
        addSection("Clubs", new ClubsPanel(ctx, student));
        addSection("My calendar", new CalendarPanel(ctx, student));
        addSection("My registrations", new MyRegistrationsPanel(ctx, student));
        addSection("Saved events", new SavedEventsPanel(ctx, student));
        addSection("Reminders", new RemindersPanel(ctx, student));
        addSection("Notifications", new NotificationPanel(ctx, student, this::refreshBadge));
        showSection("Home");
    }
}
