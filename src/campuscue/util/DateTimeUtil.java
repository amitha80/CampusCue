package campuscue.util;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Date;

/**
 * Shared ISO formats (blueprint 6.2) and display helpers.
 */
public final class DateTimeUtil {

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    public static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy");
    public static final DateTimeFormatter DISPLAY_DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private DateTimeUtil() {
    }

    public static LocalDate parseDate(String s) {
        return LocalDate.parse(s.trim(), DATE);
    }

    public static LocalTime parseTime(String s) {
        return LocalTime.parse(s.trim(), TIME);
    }

    public static LocalDateTime parseDateTime(String s) {
        String t = s.trim();
        try {
            return LocalDateTime.parse(t, DATE_TIME);
        } catch (DateTimeParseException e) {
            return LocalDateTime.parse(t); // tolerate yyyy-MM-ddTHH:mm without seconds
        }
    }

    public static String format(LocalDate d) {
        return d == null ? "" : d.format(DATE);
    }

    public static String format(LocalTime t) {
        return t == null ? "" : t.format(TIME);
    }

    public static String format(LocalDateTime dt) {
        return dt == null ? "" : dt.withNano(0).format(DATE_TIME);
    }

    public static String display(LocalDateTime dt) {
        return dt == null ? "" : dt.format(DISPLAY_DATE_TIME);
    }

    public static String display(LocalDate d) {
        return d == null ? "" : d.format(DISPLAY_DATE);
    }

    /** Human readable countdown, e.g. "2d 4h 10m" or "45s". */
    public static String countdown(LocalDateTime from, LocalDateTime to) {
        Duration d = Duration.between(from, to);
        if (d.isNegative() || d.isZero()) {
            return "Started";
        }
        long totalSeconds = d.getSeconds();
        long days = totalSeconds / 86_400;
        long hours = (totalSeconds % 86_400) / 3_600;
        long minutes = (totalSeconds % 3_600) / 60;
        long seconds = totalSeconds % 60;
        if (days > 0) {
            return days + "d " + hours + "h " + minutes + "m";
        }
        if (hours > 0) {
            return hours + "h " + minutes + "m";
        }
        if (minutes > 0) {
            return minutes + "m " + seconds + "s";
        }
        return seconds + "s";
    }

    // --- java.util.Date bridges for Swing JSpinner ---

    public static Date toDate(LocalDateTime dt) {
        return Date.from(dt.atZone(ZoneId.systemDefault()).toInstant());
    }

    public static LocalDateTime toLocalDateTime(Date date) {
        return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault()).withSecond(0).withNano(0);
    }
}
