package campuscue.exceptions;

/** An event's data breaks a business rule (end before start, deadline after start...). */
public class InvalidEventException extends ValidationException {

    public InvalidEventException(String message) {
        super(message);
    }
}
