package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.model.Event;
import campuscue.model.Registration;
import campuscue.model.User;
import campuscue.util.DateTimeUtil;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/** Registration history with cancel (UC06, F08). */
public class MyRegistrationsPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final User student;
    private final Model model = new Model();
    private final JTable table = new JTable(model);

    public MyRegistrationsPanel(AppContext ctx, User student) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.student = student;
        UIStyle.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(260);

        JButton details = UIStyle.secondaryButton("View details");
        details.addActionListener(e -> {
            Row r = selected();
            if (r != null && r.event != null) {
                new EventDetailsDialog(SwingUtilities.getWindowAncestor(this), ctx, student, r.event).setVisible(true);
                refresh();
            }
        });
        JButton cancel = UIStyle.dangerButton("Cancel registration");
        cancel.addActionListener(e -> {
            Row r = selected();
            if (r == null) {
                return;
            }
            if (!r.registration.isActive()) {
                UIStyle.showInfo(this, "This registration is already cancelled.");
                return;
            }
            if (UIStyle.confirm(this, "Cancel your registration for \"" + r.title() + "\"?")) {
                UIStyle.attempt(this, () -> ctx.getRegistrationService().cancel(student, r.registration.getEventId()),
                        "Registration cancelled.");
                refresh();
            }
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(details);
        actions.add(cancel);
        add(UIStyle.page("My registrations", "Every registration you have made, including cancelled ones.",
                actions, UIStyle.scroll(table)), BorderLayout.CENTER);
    }

    private Row selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UIStyle.showInfo(this, "Select a registration first.");
            return null;
        }
        return model.rows.get(table.convertRowIndexToModel(row));
    }

    @Override
    public void refresh() {
        try {
            List<Row> rows = new ArrayList<>();
            for (Registration r : ctx.getRegistrationService().getRegistrationHistory(student)) {
                rows.add(new Row(r, ctx.getEventService().findById(r.getEventId()).orElse(null)));
            }
            model.rows = rows;
            model.fireTableDataChanged();
        } catch (Exception e) {
            UIStyle.showError(this, e);
        }
    }

    private static class Row {
        final Registration registration;
        final Event event;

        Row(Registration registration, Event event) {
            this.registration = registration;
            this.event = event;
        }

        String title() {
            return event == null ? registration.getEventId() : event.getTitle();
        }
    }

    private static class Model extends AbstractTableModel {
        private final String[] cols = {"Event", "Date", "Time", "Venue", "Event status", "Registration", "Registered on"};
        List<Row> rows = new ArrayList<>();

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
        public Class<?> getColumnClass(int c) {
            return c == 4 ? campuscue.model.EventStatus.class : String.class;
        }

        @Override
        public Object getValueAt(int r, int c) {
            Row row = rows.get(r);
            Event e = row.event;
            switch (c) {
                case 0:
                    return row.title();
                case 1:
                    return e == null ? "" : DateTimeUtil.format(e.getDate());
                case 2:
                    return e == null ? "" : DateTimeUtil.format(e.getStartTime()) + "–" + DateTimeUtil.format(e.getEndTime());
                case 3:
                    return e == null ? "" : e.getVenue();
                case 4:
                    return e == null ? null : e.getStatus();
                case 5:
                    return row.registration.getStatus().name();
                default:
                    return DateTimeUtil.display(row.registration.getRegisteredAt());
            }
        }
    }
}
