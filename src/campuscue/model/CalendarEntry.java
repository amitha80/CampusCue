package campuscue.model;

/** An event shown in a student's calendar, flagged as registered and/or bookmarked. */
public class CalendarEntry {

    private final Event event;
    private final boolean registered;
    private final boolean bookmarked;

    public CalendarEntry(Event event, boolean registered, boolean bookmarked) {
        this.event = event;
        this.registered = registered;
        this.bookmarked = bookmarked;
    }

    public Event getEvent() {
        return event;
    }

    public boolean isRegistered() {
        return registered;
    }

    public boolean isBookmarked() {
        return bookmarked;
    }

    public String getLabel() {
        if (registered && bookmarked) {
            return "Registered • Saved";
        }
        return registered ? "Registered" : "Saved";
    }
}
