package campuscue.exceptions;

/** No seats remain for the event. */
public class EventFullException extends CampusCueException {

    public EventFullException(String message) {
        super(message);
    }
}
