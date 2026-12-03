package campuscue.exceptions;

/** Registration is not possible: deadline passed, event cancelled, pending or already started. */
public class RegistrationClosedException extends CampusCueException {

    public RegistrationClosedException(String message) {
        super(message);
    }
}
