package campuscue.service;

import campuscue.exceptions.DataAccessException;
import campuscue.model.Event;
import campuscue.util.CSVHandler;
import campuscue.util.DateTimeUtil;
import campuscue.util.FileManager;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * F16 – export events to CSV (spreadsheets) or iCalendar .ics (importable
 * into Google/Outlook/Apple calendars). The service builds the text; the
 * {@link FileManager} performs the actual write.
 */
public class ExportService {

    private static final DateTimeFormatter ICS_LOCAL = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");

    private final FileManager fileManager;
    private final EventService eventService;

    public ExportService(FileManager fileManager, EventService eventService) {
        this.fileManager = fileManager;
        this.eventService = eventService;
    }

    public void exportCsv(List<Event> events, Path target) throws DataAccessException {
        String[] header = {"eventId", "title", "type", "category", "date", "startTime", "endTime", "venue",
                "organiser", "registrationDeadline", "status", "description"};
        List<List<String>> rows = new ArrayList<>();
        for (Event e : events) {
            rows.add(Arrays.asList(e.getEventId(), e.getTitle(), e.getEventType().getDisplayName(), e.getCategory(),
                    DateTimeUtil.format(e.getDate()), DateTimeUtil.format(e.getStartTime()),
                    DateTimeUtil.format(e.getEndTime()), e.getVenue(), eventService.getOrganiserName(e),
                    DateTimeUtil.format(e.getRegistrationDeadline()), e.getStatus().name(), e.getDescription()));
        }
        write(target, CSVHandler.toCsv(header, rows));
    }

    public void exportIcs(List<Event> events, Path target) throws DataAccessException {
        write(target, buildIcs(events));
    }

    /** RFC 5545 calendar text with CRLF line endings and folded long lines. */
    public String buildIcs(List<Event> events) {
        StringBuilder sb = new StringBuilder();
        line(sb, "BEGIN:VCALENDAR");
        line(sb, "VERSION:2.0");
        line(sb, "PRODID:-//CampusCue//Event Export//EN");
        line(sb, "CALSCALE:GREGORIAN");
        String stamp = LocalDateTime.now().format(ICS_LOCAL);
        for (Event e : events) {
            line(sb, "BEGIN:VEVENT");
            line(sb, "UID:" + e.getEventId() + "@campuscue");
            line(sb, "DTSTAMP:" + stamp);
            line(sb, "DTSTART:" + e.getStartDateTime().format(ICS_LOCAL));
            line(sb, "DTEND:" + e.getEndDateTime().format(ICS_LOCAL));
            line(sb, "SUMMARY:" + icsText(e.getTitle()));
            line(sb, "LOCATION:" + icsText(e.getVenue()));
            line(sb, "DESCRIPTION:" + icsText(e.displayDetails() + "\n" + e.getDescription()));
            line(sb, "CATEGORIES:" + icsText(e.getCategory()));
            if (e.getStatus().name().equals("CANCELLED")) {
                line(sb, "STATUS:CANCELLED");
            }
            line(sb, "END:VEVENT");
        }
        line(sb, "END:VCALENDAR");
        return sb.toString();
    }

    private static String icsText(String s) {
        return s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,")
                .replace("\r\n", "\\n").replace("\n", "\\n");
    }

    private static void line(StringBuilder sb, String content) {
        // fold at 73 chars: continuation lines start with a single space
        String rest = content;
        boolean first = true;
        while (rest.length() > 73) {
            sb.append(first ? "" : " ").append(rest, 0, 73).append("\r\n");
            rest = rest.substring(73);
            first = false;
        }
        sb.append(first ? "" : " ").append(rest).append("\r\n");
    }

    private void write(Path target, String content) throws DataAccessException {
        try {
            fileManager.writeTextFile(target, content);
        } catch (IOException e) {
            throw new DataAccessException("Could not write " + target.getFileName() + ": " + e.getMessage(), e);
        }
    }
}
