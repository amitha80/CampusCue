package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.model.CalendarEntry;
import campuscue.model.DateRange;
import campuscue.model.Event;
import campuscue.model.EventConflict;
import campuscue.model.EventStatus;
import campuscue.model.User;
import campuscue.util.DateTimeUtil;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.ListCellRenderer;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * "My calendar" (UC08, F09, F13): a month grid of registered (indigo) and
 * saved (orange) events, an agenda list for the selected day and a warning
 * banner when registered events overlap.
 */
public class CalendarPanel extends JPanel implements Refreshable {

    private static final Color REGISTERED = UIStyle.PRIMARY;
    private static final Color SAVED = UIStyle.ACCENT;

    private final AppContext ctx;
    private final User student;
    private YearMonth month;
    private LocalDate selected;
    private final JLabel monthLabel = UIStyle.heading("");
    private final JPanel grid = new JPanel(new GridLayout(0, 7, 4, 4));
    private final JPanel conflictBanner = new JPanel(new BorderLayout());
    private final JLabel conflictText = new JLabel();
    private final JLabel agendaTitle = UIStyle.heading("");
    private final DefaultListModel<CalendarEntry> agendaModel = new DefaultListModel<>();
    private final JList<CalendarEntry> agenda = new JList<>(agendaModel);
    private List<CalendarEntry> entries = new ArrayList<>();

    public CalendarPanel(AppContext ctx, User student) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.student = student;
        LocalDate today = LocalDateTime.now(ctx.getClock()).toLocalDate();
        this.month = YearMonth.from(today);
        this.selected = today;

        JButton prev = UIStyle.secondaryButton("<");
        prev.addActionListener(e -> {
            month = month.minusMonths(1);
            selected = null;
            refresh();
        });
        JButton next = UIStyle.secondaryButton(">");
        next.addActionListener(e -> {
            month = month.plusMonths(1);
            selected = null;
            refresh();
        });
        JButton todayBtn = UIStyle.secondaryButton("Today");
        todayBtn.addActionListener(e -> {
            LocalDate t = LocalDateTime.now(ctx.getClock()).toLocalDate();
            month = YearMonth.from(t);
            selected = t;
            refresh();
        });
        JButton export = UIStyle.secondaryButton("Export to calendar (.ics)");
        export.addActionListener(e -> {
            List<Event> list = new ArrayList<>();
            for (CalendarEntry c : ctx.getCalendarService().getCalendarEvents(student.getUserId(), null)) {
                if (c.isRegistered()) {
                    list.add(c.getEvent());
                }
            }
            ExportHelper.exportIcs(this, ctx, list, "my_campuscue_events");
        });

        JPanel nav = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        nav.setOpaque(false);
        nav.add(prev);
        nav.add(next);
        nav.add(todayBtn);
        nav.add(monthLabel);
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        legend.setOpaque(false);
        legend.add(legendDot(REGISTERED, "Registered"));
        legend.add(legendDot(SAVED, "Saved"));
        legend.add(export);
        JPanel navRow = new JPanel(new BorderLayout());
        navRow.setOpaque(false);
        navRow.add(nav, BorderLayout.WEST);
        navRow.add(legend, BorderLayout.EAST);

        conflictBanner.setBackground(UIStyle.WARNING_BG);
        conflictBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, UIStyle.WARNING),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        conflictText.setForeground(UIStyle.WARNING);
        conflictBanner.add(conflictText);

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(conflictBanner, BorderLayout.NORTH);
        top.add(navRow, BorderLayout.SOUTH);

        grid.setOpaque(false);
        JPanel calendarArea = new JPanel(new BorderLayout(0, 10));
        calendarArea.setOpaque(false);
        calendarArea.add(top, BorderLayout.NORTH);
        calendarArea.add(grid, BorderLayout.CENTER);

        agenda.setCellRenderer(new AgendaRenderer());
        agenda.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && agenda.getSelectedValue() != null) {
                    new EventDetailsDialog(SwingUtilities.getWindowAncestor(CalendarPanel.this), ctx, student,
                            agenda.getSelectedValue().getEvent()).setVisible(true);
                    refresh();
                }
            }
        });
        JPanel side = UIStyle.card();
        side.setPreferredSize(new Dimension(300, 0));
        side.add(agendaTitle, BorderLayout.NORTH);
        side.add(UIStyle.scroll(agenda), BorderLayout.CENTER);
        side.add(UIStyle.muted("Double-click an event for details."), BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);
        body.add(calendarArea, BorderLayout.CENTER);
        body.add(side, BorderLayout.EAST);
        add(UIStyle.page("My calendar", "Your registered and saved events by date.", null, body), BorderLayout.CENTER);
    }

    private JPanel legendDot(Color c, String text) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        p.setOpaque(false);
        JLabel dot = new JLabel("■");
        dot.setForeground(c);
        p.add(dot);
        p.add(UIStyle.muted(text));
        return p;
    }

    @Override
    public void refresh() {
        monthLabel.setText("  " + month.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + month.getYear());
        entries = ctx.getCalendarService().getCalendarEvents(student.getUserId(),
                DateRange.ofMonth(month.getYear(), month.getMonthValue()));

        List<EventConflict> conflicts = ctx.getCalendarService().checkConflicts(student.getUserId());
        conflictBanner.setVisible(!conflicts.isEmpty());
        if (!conflicts.isEmpty()) {
            StringBuilder sb = new StringBuilder("<html><body style='width:560px'><b>Schedule conflict" + (conflicts.size() > 1 ? "s" : "") + ":</b> ");
            for (int i = 0; i < conflicts.size(); i++) {
                sb.append(i > 0 ? "<br>" : "").append(Toast.escape(conflicts.get(i).describe()));
            }
            conflictText.setText(sb.append("</html>").toString());
        }
        buildGrid();
        updateAgenda();
        revalidate();
        repaint();
    }

    private void buildGrid() {
        grid.removeAll();
        for (DayOfWeek d : DayOfWeek.values()) {
            JLabel h = new JLabel(d.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), SwingConstants.CENTER);
            h.setFont(UIStyle.BODY_BOLD);
            h.setForeground(UIStyle.MUTED);
            grid.add(h);
        }
        Map<LocalDate, List<CalendarEntry>> byDay = new HashMap<>();
        for (CalendarEntry c : entries) {
            byDay.computeIfAbsent(c.getEvent().getDate(), k -> new ArrayList<>()).add(c);
        }
        LocalDate first = month.atDay(1);
        int offset = first.getDayOfWeek().getValue() - 1; // Monday = 0
        for (int i = 0; i < offset; i++) {
            grid.add(emptyCell());
        }
        LocalDate today = LocalDateTime.now(ctx.getClock()).toLocalDate();
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            LocalDate date = month.atDay(day);
            grid.add(dayCell(date, byDay.getOrDefault(date, new ArrayList<CalendarEntry>()), date.equals(today)));
        }
        int cells = offset + month.lengthOfMonth();
        for (int i = cells; i < 42; i++) {
            grid.add(emptyCell());
        }
    }

    private JPanel emptyCell() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        return p;
    }

    private JPanel dayCell(LocalDate date, List<CalendarEntry> dayEntries, boolean isToday) {
        JPanel cell = new JPanel(new BorderLayout());
        boolean isSelected = date.equals(selected);
        cell.setBackground(isSelected ? UIStyle.INFO_BG : UIStyle.SURFACE);
        cell.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(isToday ? UIStyle.PRIMARY : UIStyle.BORDER, isToday ? 2 : 1),
                BorderFactory.createEmptyBorder(3, 5, 3, 5)));
        cell.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JLabel num = new JLabel(String.valueOf(date.getDayOfMonth()));
        num.setFont(isToday ? UIStyle.BODY_BOLD : UIStyle.SMALL);
        num.setForeground(isToday ? UIStyle.PRIMARY : UIStyle.TEXT);
        cell.add(num, BorderLayout.NORTH);
        JPanel items = new JPanel(new GridLayout(0, 1, 0, 1));
        items.setOpaque(false);
        int shown = 0;
        for (CalendarEntry c : dayEntries) {
            if (shown == 2) {
                JLabel more = UIStyle.muted("+" + (dayEntries.size() - 2) + " more");
                items.add(more);
                break;
            }
            JLabel l = new JLabel(c.getEvent().getTitle());
            l.setOpaque(true);
            boolean cancelled = c.getEvent().getStatus() == EventStatus.CANCELLED;
            l.setBackground(cancelled ? UIStyle.MUTED : c.isRegistered() ? REGISTERED : SAVED);
            l.setForeground(Color.WHITE);
            l.setFont(UIStyle.SMALL);
            l.setBorder(BorderFactory.createEmptyBorder(1, 4, 1, 4));
            items.add(l);
            shown++;
        }
        cell.add(items, BorderLayout.CENTER);
        cell.setPreferredSize(new Dimension(90, 70));
        cell.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                selected = date;
                buildGrid();
                updateAgenda();
                grid.revalidate();
                grid.repaint();
            }
        });
        return cell;
    }

    private void updateAgenda() {
        agendaModel.clear();
        if (selected != null && YearMonth.from(selected).equals(month)) {
            agendaTitle.setText(selected.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)));
            for (CalendarEntry c : entries) {
                if (c.getEvent().getDate().equals(selected)) {
                    agendaModel.addElement(c);
                }
            }
        } else {
            agendaTitle.setText("This month");
            for (CalendarEntry c : entries) {
                agendaModel.addElement(c);
            }
        }
    }

    /** Two-line agenda cell: title + time, venue and registered/saved label. */
    private static class AgendaRenderer extends JPanel implements ListCellRenderer<CalendarEntry> {
        private final JLabel title = new JLabel();
        private final JLabel meta = new JLabel();

        AgendaRenderer() {
            super(new BorderLayout(0, 2));
            setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
            title.setFont(UIStyle.BODY_BOLD);
            meta.setFont(UIStyle.SMALL);
            add(title, BorderLayout.NORTH);
            add(meta, BorderLayout.CENTER);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends CalendarEntry> list, CalendarEntry value,
                                                      int index, boolean isSelected, boolean cellHasFocus) {
            Event e = value.getEvent();
            title.setText(e.getTitle() + (e.getStatus() == EventStatus.CANCELLED ? "  (cancelled)" : ""));
            title.setForeground(value.isRegistered() ? REGISTERED : SAVED);
            meta.setText(DateTimeUtil.format(e.getDate()) + "  " + DateTimeUtil.format(e.getStartTime()) + "–"
                    + DateTimeUtil.format(e.getEndTime()) + "  •  " + e.getVenue() + "  •  " + value.getLabel());
            meta.setForeground(UIStyle.MUTED);
            setBackground(isSelected ? UIStyle.INFO_BG : UIStyle.SURFACE);
            return this;
        }
    }
}
