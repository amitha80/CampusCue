package campuscue.exceptions;

/**
 * Root of all checked, user-facing CampusCue exceptions. Its message is
 * written for the end user and is shown directly in dialogs.
 */
public class CampusCueException extends Exception {

    public CampusCueException(String message) {
        super(message);
    }

    public CampusCueException(String message, Throwable cause) {
        super(message, cause);
    }
}
