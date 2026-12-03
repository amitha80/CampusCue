package campuscue.model;

import java.time.LocalDateTime;

/**
 * An organiser who submits events on behalf of a club and may manage only the
 * events they own.
 */
public class ClubRepresentative extends User {

    private String clubId;
    private String clubName;

    public ClubRepresentative(String userId, String name, String email, String passwordHash,
                              boolean active, LocalDateTime createdAt, String clubId, String clubName) {
        super(userId, name, email, passwordHash, active, createdAt);
        setClub(clubId, clubName);
    }

    @Override
    public Role getRole() {
        return Role.CLUB_REP;
    }

    @Override
    public String displayDashboard() {
        return "Club workspace for " + clubName + ": submit events and track approvals and registrations.";
    }

    /** Ownership rule (integrity rule 6.2): only the organiser may manage the event. */
    @Override
    public boolean canManageEvent(Event event) {
        return event != null && getUserId().equals(event.getOrganiserId());
    }

    @Override
    public boolean canSubmitEvents() {
        return true;
    }

    public String getClubId() {
        return clubId;
    }

    public String getClubName() {
        return clubName;
    }

    public final void setClub(String clubId, String clubName) {
        if (clubName == null || clubName.trim().isEmpty()) {
            throw new IllegalArgumentException("Club name is required");
        }
        this.clubId = clubId == null ? "" : clubId.trim();
        this.clubName = clubName.trim();
    }
}
