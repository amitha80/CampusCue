package campuscue.model;

/**
 * An official university club or association (clubs.csv). Club representatives
 * belong to exactly one club through {@link ClubRepresentative#getClubId()}.
 */
public class Club {

    private final String clubId;
    private final String name;
    private final ClubGroup group;
    private final String category;
    private final String description;

    public Club(String clubId, String name, ClubGroup group, String category, String description) {
        if (clubId == null || clubId.trim().isEmpty() || name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Club ID and name are required");
        }
        this.clubId = clubId.trim();
        this.name = name.trim();
        this.group = group == null ? ClubGroup.STUDENT_CLUB : group;
        this.category = category == null ? "Other" : category.trim();
        this.description = description == null ? "" : description.trim();
    }

    public String getClubId() {
        return clubId;
    }

    public String getName() {
        return name;
    }

    public ClubGroup getGroup() {
        return group;
    }

    /** The event category this club's events usually fall into. */
    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return name; // shown directly in combo boxes
    }
}
