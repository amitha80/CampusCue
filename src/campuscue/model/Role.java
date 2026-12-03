package campuscue.model;

/** The three user roles. Stored in CSV by {@link #name()}. */
public enum Role {
    STUDENT("Student"),
    CLUB_REP("Club Representative"),
    ADMIN("Administrator");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static Role fromString(String value) {
        return Role.valueOf(value.trim().toUpperCase());
    }

    @Override
    public String toString() {
        return displayName;
    }
}
