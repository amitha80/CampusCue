package campuscue.exceptions;

/**
 * The logged-in user's role does not allow the operation. Thrown by services,
 * so permissions hold even if a GUI button were wrongly visible (blueprint 13.1).
 */
public class AuthorizationException extends CampusCueException {

    public AuthorizationException(String message) {
        super(message);
    }
}
