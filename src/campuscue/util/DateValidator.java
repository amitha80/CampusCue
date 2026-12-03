package campuscue.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Pure date/time rules used by the services. Kept free of I/O and Swing so it
 * can be unit tested in isolation.
 */
public final class DateValidator {

    private DateValidator() {
    }

    public static boolean isEndAfterStart(LocalTime start, LocalTime end) {
        return start != null && end != null && end.isAfter(start);
    }

    /**
     * Blueprint 8.4: two intervals on the same date overlap when
     * {@code startA < endB && startB < endA}. Touching intervals
     * (10:00-11:00 and 11:00-12:00) do not overlap.
     */
    public static boolean overlaps(LocalDate dateA, LocalTime startA, LocalTime endA,
                                   LocalDate dateB, LocalTime startB, LocalTime endB) {
        if (dateA == null || dateB == null || !dateA.equals(dateB)) {
            return false;
        }
        return startA.isBefore(endB) && startB.isBefore(endA);
    }

    /** Registration is allowed up to and including the deadline instant. */
    public static boolean isOnOrBefore(LocalDateTime now, LocalDateTime deadline) {
        return deadline != null && !now.isAfter(deadline);
    }

    public static boolean isInFuture(LocalDateTime candidate, LocalDateTime now) {
        return candidate != null && candidate.isAfter(now);
    }

    public static boolean isDeadlineValid(LocalDateTime deadline, LocalDateTime eventStart) {
        return deadline != null && eventStart != null && !deadline.isAfter(eventStart);
    }
}
