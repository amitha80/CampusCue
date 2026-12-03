package campuscue.app;

import campuscue.exceptions.AuthenticationException;
import campuscue.exceptions.CampusCueException;
import campuscue.gui.AdminDashboard;
import campuscue.gui.BaseDashboard;
import campuscue.gui.ClubDashboard;
import campuscue.gui.LoginPanel;
import campuscue.gui.MainFrame;
import campuscue.gui.RegisterPanel;
import campuscue.gui.StudentDashboard;
import campuscue.gui.UIStyle;
import campuscue.model.Admin;
import campuscue.model.ClubRepresentative;
import campuscue.model.Reminder;
import campuscue.model.Student;
import campuscue.model.User;

import javax.swing.SwingUtilities;
import java.util.List;

/**
 * Navigation and session coordination: login → role dashboard → logout.
 * Lives on the Swing EDT; all screens call back into this controller.
 */
public class AppController {

    private final AppContext context;
    private final MainFrame frame;
    private BaseDashboard currentDashboard;

    public AppController(AppContext context) {
        this.context = context;
        this.frame = new MainFrame(this);
    }

    public AppContext getContext() {
        return context;
    }

    public MainFrame getFrame() {
        return frame;
    }

    public void start(boolean seeded) {
        showLogin();
        frame.setVisible(true);
        List<String> warnings = context.getLoadWarnings();
        if (!warnings.isEmpty()) {
            StringBuilder sb = new StringBuilder("Some data records could not be read and were skipped:\n\n");
            for (int i = 0; i < Math.min(12, warnings.size()); i++) {
                sb.append("• ").append(warnings.get(i)).append('\n');
            }
            if (warnings.size() > 12) {
                sb.append("… and ").append(warnings.size() - 12).append(" more.\n");
            }
            UIStyle.showInfo(frame, sb.toString());
        }
        if (seeded) {
            UIStyle.showInfo(frame, "Demo data was created in:\n" + context.getFileManager().getDataDir()
                    + "\n\nSee README.md for the demo accounts.");
        }
    }

    public void showLogin() {
        disposeDashboard();
        frame.setScreen(new LoginPanel(this), "Sign in");
    }

    public void showRegister() {
        frame.setScreen(new RegisterPanel(this), "Create account");
    }

    /** UC01 – authenticates and routes to the dashboard for the user's role. */
    public void login(String email, String password) throws AuthenticationException {
        User user = context.getAuthService().login(email, password);
        openDashboard(user);
    }

    private void openDashboard(User user) {
        disposeDashboard();
        BaseDashboard dashboard;
        if (user instanceof Student) {
            dashboard = new StudentDashboard(this, (Student) user);
        } else if (user instanceof ClubRepresentative) {
            dashboard = new ClubDashboard(this, (ClubRepresentative) user);
        } else if (user instanceof Admin) {
            dashboard = new AdminDashboard(this, (Admin) user);
        } else {
            throw new IllegalStateException("Unknown user type");
        }
        currentDashboard = dashboard;
        frame.setScreen(dashboard, user.getRole().getDisplayName());

        if (user instanceof Student) {
            try {
                List<Reminder> overdue = context.getReminderService().startSession((Student) user);
                dashboard.refreshAll();
                if (!overdue.isEmpty()) {
                    final int n = overdue.size();
                    SwingUtilities.invokeLater(() -> UIStyle.showInfo(frame, n + " reminder"
                            + (n == 1 ? " was" : "s were") + " due while you were away. See Notifications."));
                }
            } catch (CampusCueException e) {
                UIStyle.showError(frame, e);
            }
        }
    }

    public void logout() {
        context.getReminderService().endSession();
        context.getAuthService().logout();
        showLogin();
    }

    private void disposeDashboard() {
        if (currentDashboard != null) {
            currentDashboard.dispose();
            currentDashboard = null;
        }
    }

    public void exit() {
        disposeDashboard();
        context.shutdown();
        frame.dispose();
        System.exit(0);
    }
}
