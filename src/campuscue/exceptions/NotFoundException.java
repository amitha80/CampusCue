package campuscue.exceptions;

/** A referenced record (user, event, reminder...) does not exist. */
public class NotFoundException extends CampusCueException {

    public NotFoundException(String message) {
        super(message);
    }
}
