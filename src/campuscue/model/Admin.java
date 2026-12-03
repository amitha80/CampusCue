package campuscue.model;

import java.time.LocalDateTime;

/** Platform administrator: reviews submissions and manages events and users. */
public class Admin extends User {

    public Admin(String userId, String name, String email, String passwordHash,
                 boolean active, LocalDateTime createdAt) {
        super(userId, name, email, passwordHash, active, createdAt);
    }

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }

    @Override
    public String displayDashboard() {
        return "Administration console: review pending submissions, manage events and oversee users.";
    }

    @Override
    public boolean canManageEvent(Event event) {
        return event != null;
    }

    @Override
    public boolean canSubmitEvents() {
        return true;
    }

    @Override
    public boolean canApproveEvents() {
        return true;
    }

    @Override
    public boolean canManageUsers() {
        return true;
    }
}
