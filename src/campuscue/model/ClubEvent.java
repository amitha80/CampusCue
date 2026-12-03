package campuscue.model;

/** Activity run by a student club (meet-up, performance, tournament...). */
public class ClubEvent extends Event {

    private String clubName = "";
    private String activityType = "";

    public ClubEvent(String eventId) {
        super(eventId);
    }

    @Override
    public EventType getEventType() {
        return EventType.CLUB_EVENT;
    }

    @Override
    public String displayDetails() {
        StringBuilder sb = new StringBuilder(baseDetails());
        sb.append("Club: ").append(clubName).append('\n');
        if (!activityType.isEmpty()) {
            sb.append("Activity: ").append(activityType).append('\n');
        }
        return sb.toString();
    }

    @Override
    public ClubEvent copyAs(String newEventId) {
        ClubEvent c = copyBaseInto(new ClubEvent(newEventId));
        c.setClubName(clubName);
        c.setActivityType(activityType);
        return c;
    }

    public String getClubName() {
        return clubName;
    }

    public void setClubName(String clubName) {
        this.clubName = clean(clubName);
    }

    public String getActivityType() {
        return activityType;
    }

    public void setActivityType(String activityType) {
        this.activityType = clean(activityType);
    }
}
