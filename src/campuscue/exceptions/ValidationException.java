package campuscue.exceptions;

/** Input failed a validation rule (blank field, bad date, weak password...). */
public class ValidationException extends CampusCueException {

    public ValidationException(String message) {
        super(message);
    }
}
