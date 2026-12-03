package campuscue.model;

/** Hands-on session led by an instructor. */
public class Workshop extends Event {

    private String instructor = "";
    private String duration = "";

    public Workshop(String eventId) {
        super(eventId);
    }

    @Override
    public EventType getEventType() {
        return EventType.WORKSHOP;
    }

    @Override
    public String displayDetails() {
        StringBuilder sb = new StringBuilder(baseDetails());
        sb.append("Instructor: ").append(instructor).append('\n');
        if (!duration.isEmpty()) {
            sb.append("Format/duration: ").append(duration).append('\n');
        }
        return sb.toString();
    }

    @Override
    public Workshop copyAs(String newEventId) {
        Workshop w = copyBaseInto(new Workshop(newEventId));
        w.setInstructor(instructor);
        w.setDuration(duration);
        return w;
    }

    public String getInstructor() {
        return instructor;
    }

    public void setInstructor(String instructor) {
        this.instructor = clean(instructor);
    }

    /** Free text such as "2 sessions" or "3 hours, bring a laptop". */
    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        this.duration = clean(duration);
    }
}
