package campuscue.model;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Abstract base of every account (abstraction + encapsulation).
 * <p>
 * Subclasses override {@link #displayDashboard()} and the permission hooks
 * ({@link #canManageEvent(Event)}, {@link #canApproveEvents()},
 * {@link #canManageUsers()}), so services ask the user object what it may do
 * instead of writing role {@code if/else} chains (polymorphism).
 */
public abstract class User {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final String userId;
    private String name;
    private String email;
    private String passwordHash;
    private boolean active;
    private final LocalDateTime createdAt;

    protected User(String userId, String name, String email, String passwordHash,
                   boolean active, LocalDateTime createdAt) {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("userId is required");
        }
        this.userId = userId;
        setName(name);
        setEmail(email);
        setPasswordHash(passwordHash);
        this.active = active;
        this.createdAt = createdAt == null ? LocalDateTime.now() : createdAt;
    }

    /** The role this concrete class represents. */
    public abstract Role getRole();

    /** Role-specific dashboard summary (overridden in each subclass). */
    public abstract String displayDashboard();

    /** May this user edit / cancel the given event? Default: no. */
    public boolean canManageEvent(Event event) {
        return false;
    }

    /** May this user submit new events? Default: no. */
    public boolean canSubmitEvents() {
        return false;
    }

    /** May this user approve or reject submissions? Default: no. */
    public boolean canApproveEvents() {
        return false;
    }

    /** May this user activate/deactivate accounts? Default: no. */
    public boolean canManageUsers() {
        return false;
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL.matcher(email.trim()).matches();
    }

    // --- getters / validated setters ---

    public String getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name is required");
        }
        this.name = name.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (!isValidEmail(email)) {
            throw new IllegalArgumentException("Invalid email: " + email);
        }
        this.email = email.trim().toLowerCase();
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        if (passwordHash == null || passwordHash.isEmpty()) {
            throw new IllegalArgumentException("Password hash is required");
        }
        this.passwordHash = passwordHash;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof User)) {
            return false;
        }
        return userId.equals(((User) o).userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId);
    }

    @Override
    public String toString() {
        return name + " (" + getRole().getDisplayName() + ")";
    }
}
