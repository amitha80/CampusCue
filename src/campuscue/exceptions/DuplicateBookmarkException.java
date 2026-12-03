package campuscue.exceptions;

/** The student has already bookmarked this event. */
public class DuplicateBookmarkException extends CampusCueException {

    public DuplicateBookmarkException(String message) {
        super(message);
    }
}
