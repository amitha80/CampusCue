package campuscue.model;

/** The two kinds of student organisation on campus. */
public enum ClubGroup {
    STUDENT_CLUB("Student club"),
    PROFESSIONAL_ASSOCIATION("Professional / technical association");

    private final String displayName;

    ClubGroup(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
