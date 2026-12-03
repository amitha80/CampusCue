package campuscue.model;

/** Talk, seminar or conference with a headline speaker. */
public class Conference extends Event {

    private String speaker = "";
    private String conferenceType = "";

    public Conference(String eventId) {
        super(eventId);
    }

    @Override
    public EventType getEventType() {
        return EventType.CONFERENCE;
    }

    @Override
    public String displayDetails() {
        StringBuilder sb = new StringBuilder(baseDetails());
        sb.append("Speaker: ").append(speaker).append('\n');
        if (!conferenceType.isEmpty()) {
            sb.append("Format: ").append(conferenceType).append('\n');
        }
        return sb.toString();
    }

    @Override
    public Conference copyAs(String newEventId) {
        Conference c = copyBaseInto(new Conference(newEventId));
        c.setSpeaker(speaker);
        c.setConferenceType(conferenceType);
        return c;
    }

    public String getSpeaker() {
        return speaker;
    }

    public void setSpeaker(String speaker) {
        this.speaker = clean(speaker);
    }

    /** e.g. "Keynote", "Panel", "Guest lecture". */
    public String getConferenceType() {
        return conferenceType;
    }

    public void setConferenceType(String conferenceType) {
        this.conferenceType = clean(conferenceType);
    }
}
