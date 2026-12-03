package campuscue.model;

import campuscue.util.DateTimeUtil;

/** Two registered events whose time intervals overlap (feature F13). */
public class EventConflict {

    private final Event first;
    private final Event second;

    public EventConflict(Event first, Event second) {
        this.first = first;
        this.second = second;
    }

    public Event getFirst() {
        return first;
    }

    public Event getSecond() {
        return second;
    }

    public String describe() {
        return "\"" + first.getTitle() + "\" (" + DateTimeUtil.format(first.getStartTime()) + "–"
                + DateTimeUtil.format(first.getEndTime()) + ") overlaps \"" + second.getTitle() + "\" ("
                + DateTimeUtil.format(second.getStartTime()) + "–" + DateTimeUtil.format(second.getEndTime())
                + ") on " + DateTimeUtil.display(first.getDate());
    }
}
