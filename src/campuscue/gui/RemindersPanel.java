package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.model.Event;
import campuscue.model.EventStatus;
import campuscue.model.Reminder;
import campuscue.model.User;
import campuscue.util.DateTimeUtil;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Custom reminders list (UC07, F10). */
public class RemindersPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final User student;
    private final Model model = new Model();
    private final JTable table = new JTable(model);

    public RemindersPanel(AppContext ctx, User student) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.student = student;
        UIStyle.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(260);

        JButton add = UIStyle.primaryButton("New reminder");
        add.addActionListener(e -> newReminder());
        JButton cancel = UIStyle.dangerButton("Cancel reminder");
        cancel.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                UIStyle.showInfo(this, "Select a reminder first.");
                return;
            }
            Reminder r = model.rows.get(table.convertRowIndexToModel(row));
            UIStyle.attempt(this, () -> ctx.getReminderService().cancelReminder(student, r.getReminderId()), null);
            refresh();
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(cancel);
        actions.add(add);
        add(UIStyle.page("Reminders", "Reminders fire as pop-ups and notifications while CampusCue is open.",
                actions, UIStyle.scroll(table)), BorderLayout.CENTER);
    }

    private void newReminder() {
        LocalDateTime now = LocalDateTime.now(ctx.getClock());
        Set<Event> choices = new LinkedHashSet<>(ctx.getRegistrationService().getRegisteredEvents(student.getUserId()));
        choices.addAll(ctx.getBookmarkService().getBookmarkedEvents(student.getUserId()));
        List<Event> upcoming = new ArrayList<>();
        for (Event e : choices) {
            if (e.getStatus() == EventStatus.APPROVED && e.isUpcoming(now)) {
                upcoming.add(e);
            }
        }
        if (upcoming.isEmpty()) {
            UIStyle.showInfo(this, "Register for or save an upcoming event first.");
            return;
        }
        new ReminderDialog(SwingUtilities.getWindowAncestor(this), ctx, student, null, upcoming).setVisible(true);
        refresh();
    }

    @Override
    public void refresh() {
        try {
            model.rows = ctx.getReminderService().getReminders(student);
            model.fireTableDataChanged();
        } catch (Exception e) {
            UIStyle.showError(this, e);
        }
    }

    private class Model extends AbstractTableModel {
        private final String[] cols = {"Event", "Event starts", "Remind at", "State"};
        List<Reminder> rows = new ArrayList<>();

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return cols.length;
        }

        @Override
        public String getColumnName(int c) {
            return cols[c];
        }

        @Override
        public Object getValueAt(int r, int c) {
            Reminder rem = rows.get(r);
            Event e = ctx.getEventService().findById(rem.getEventId()).orElse(null);
            switch (c) {
                case 0:
                    return e == null ? rem.getEventId() : e.getTitle();
                case 1:
                    return e == null ? "" : DateTimeUtil.display(e.getStartDateTime());
                case 2:
                    return DateTimeUtil.display(rem.getReminderTime());
                default:
                    if (rem.getStatus().name().equals("CANCELLED")) {
                        return "Cancelled";
                    }
                    return rem.isTriggered() ? "Sent" : "Scheduled";
            }
        }
    }
}
