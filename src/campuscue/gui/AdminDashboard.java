package campuscue.gui;

import campuscue.app.AppController;
import campuscue.model.Admin;

/** Administrator dashboard: overview, approval queue, all events, users and notifications. */
public class AdminDashboard extends BaseDashboard {

    public AdminDashboard(AppController controller, Admin admin) {
        super(controller, admin);
        addSection("Overview", new AdminOverviewPanel(ctx, admin, () -> showSection("Pending approvals")));
        addSection("Pending approvals", new PendingApprovalsPanel(ctx, admin, this::refreshBadge));
        addSection("All events", new ManagedEventsPanel(ctx, admin, "All events",
                "Edit or cancel any event. Filter by status to audit submissions."));
        addSection("Users", new UserManagementPanel(ctx, admin));
        addSection("Clubs", new ClubsPanel(ctx, admin));
        addSection("Explore events", new EventBrowserPanel(ctx, admin));
        addSection("Notifications", new NotificationPanel(ctx, admin, this::refreshBadge));
        showSection("Overview");
    }
}
