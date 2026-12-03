package campuscue.exceptions;

/** The student already has an active registration for this event. */
public class DuplicateRegistrationException extends CampusCueException {

    public DuplicateRegistrationException(String message) {
        super(message);
    }
}
