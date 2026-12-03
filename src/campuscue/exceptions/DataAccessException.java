package campuscue.exceptions;

/**
 * Reading or writing a data file failed. The GUI must never show a success
 * message when this is thrown (blueprint test T16).
 */
public class DataAccessException extends CampusCueException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
