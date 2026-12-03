package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.model.Event;
import campuscue.model.EventStatus;
import campuscue.util.DateTimeUtil;

import javax.swing.table.AbstractTableModel;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reusable {@link javax.swing.JTable} model for event lists. Each screen picks
 * the columns it needs. Organiser names and seat counts are cached per
 * {@link #setEvents} call, so repainting never re-reads files (NFR performance).
 */
public class EventTableModel extends AbstractTableModel {

    public enum Column {
        ID("ID"), TITLE("Title"), TYPE("Type"), CATEGORY("Category"), DATE("Date"), TIME("Time"),
        VENUE("Venue"), ORGANISER("Organiser"), SEATS("Seats"), STATUS("Status"), STARTS_IN("Starts in"),
        DEADLINE("Register by"), SUBMITTED("Submitted");

        private final String label;

        Column(String label) {
            this.label = label;
        }
    }

    private final AppContext ctx;
    private final List<Column> columns;
    private List<Event> events = new ArrayList<>();
    private Map<String, Integer> counts = new HashMap<>();
    private final Map<String, String> organisers = new HashMap<>();

    public EventTableModel(AppContext ctx, Column... columns) {
        this.ctx = ctx;
        this.columns = Collections.unmodifiableList(Arrays.asList(columns));
    }

    public void setEvents(List<Event> events) {
        this.events = new ArrayList<>(events);
        this.counts = ctx.getRegistrationService().getRegistrationCounts();
        organisers.clear();
        for (Event e : events) {
            organisers.computeIfAbsent(e.getOrganiserId(), id -> ctx.getEventService().getOrganiserName(e));
        }
        fireTableDataChanged();
    }

    public Event getEventAt(int modelRow) {
        return events.get(modelRow);
    }

    public List<Event> getEvents() {
        return Collections.unmodifiableList(events);
    }

    /** Re-renders only the countdown column (called by a Swing timer). */
    public void tick() {
        int col = columns.indexOf(Column.STARTS_IN);
        if (col >= 0 && !events.isEmpty()) {
            for (int r = 0; r < events.size(); r++) {
                fireTableCellUpdated(r, col);
            }
        }
    }

    @Override
    public int getRowCount() {
        return events.size();
    }

    @Override
    public int getColumnCount() {
        return columns.size();
    }

    @Override
    public String getColumnName(int column) {
        return columns.get(column).label;
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return columns.get(columnIndex) == Column.STATUS ? EventStatus.class : String.class;
    }

    @Override
    public Object getValueAt(int row, int column) {
        Event e = events.get(row);
        switch (columns.get(column)) {
            case ID:
                return e.getEventId();
            case TITLE:
                return e.getTitle();
            case TYPE:
                return e.getEventType().getDisplayName();
            case CATEGORY:
                return e.getCategory();
            case DATE:
                return DateTimeUtil.format(e.getDate());
            case TIME:
                return DateTimeUtil.format(e.getStartTime()) + "–" + DateTimeUtil.format(e.getEndTime());
            case VENUE:
                return e.getVenue();
            case ORGANISER:
                return organisers.getOrDefault(e.getOrganiserId(), "");
            case SEATS:
                return counts.getOrDefault(e.getEventId(), 0) + " / " + e.getCapacity();
            case STATUS:
                return e.getStatus();
            case STARTS_IN:
                return DateTimeUtil.countdown(LocalDateTime.now(ctx.getClock()), e.getStartDateTime());
            case DEADLINE:
                return DateTimeUtil.display(e.getRegistrationDeadline());
            case SUBMITTED:
                return DateTimeUtil.display(e.getCreatedAt());
            default:
                return "";
        }
    }
}
