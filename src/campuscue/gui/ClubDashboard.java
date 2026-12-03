package campuscue.gui;

import campuscue.app.AppController;
import campuscue.model.ClubRepresentative;

/** Club representative dashboard: own submissions, the public catalogue and notifications. */
public class ClubDashboard extends BaseDashboard {

    public ClubDashboard(AppController controller, ClubRepresentative rep) {
        super(controller, rep);
        addSection("My events", new ManagedEventsPanel(ctx, rep, rep.getClubName() + " – events",
                "Submit events, track approval status and registrations. Rejected events can be edited and resubmitted."));
        addSection("Explore events", new EventBrowserPanel(ctx, rep));
        addSection("Clubs", new ClubsPanel(ctx, rep));
        addSection("Notifications", new NotificationPanel(ctx, rep, this::refreshBadge));
        showSection("My events");
    }
}
