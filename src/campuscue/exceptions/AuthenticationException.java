package campuscue.exceptions;

/** Login failed: unknown email, wrong password or inactive account. */
public class AuthenticationException extends CampusCueException {

    public AuthenticationException(String message) {
        super(message);
    }
}
