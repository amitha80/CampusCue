package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.model.Event;
import campuscue.model.EventStatus;
import campuscue.model.User;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Event management table. For a club representative it shows their own
 * submissions (Club Dashboard); for an administrator it shows every event
 * (UC12). Ownership is enforced again in {@code EventService}.
 */
public class ManagedEventsPanel extends JPanel implements Refreshable {

    private static final String ALL = "All statuses";

    private final AppContext ctx;
    private final User actor;
    private final EventTableModel model;
    private final JTable table;
    private final JComboBox<Object> statusFilter = new JComboBox<>();

    public ManagedEventsPanel(AppContext ctx, User actor, String title, String subtitle) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.actor = actor;
        model = actor.canApproveEvents()
                ? new EventTableModel(ctx, EventTableModel.Column.ID, EventTableModel.Column.TITLE,
                EventTableModel.Column.TYPE, EventTableModel.Column.DATE, EventTableModel.Column.TIME,
                EventTableModel.Column.ORGANISER, EventTableModel.Column.SEATS, EventTableModel.Column.STATUS)
                : new EventTableModel(ctx, EventTableModel.Column.TITLE, EventTableModel.Column.TYPE,
                EventTableModel.Column.DATE, EventTableModel.Column.TIME, EventTableModel.Column.VENUE,
                EventTableModel.Column.SEATS, EventTableModel.Column.STATUS, EventTableModel.Column.SUBMITTED);
        table = new JTable(model);
        UIStyle.styleTable(table);
        table.getColumnModel().getColumn(actor.canApproveEvents() ? 1 : 0).setPreferredWidth(240);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    details();
                }
            }
        });

        statusFilter.addItem(ALL);
        for (EventStatus s : EventStatus.values()) {
            statusFilter.addItem(s);
        }
        statusFilter.addActionListener(e -> refresh());

        JButton create = UIStyle.primaryButton(actor.canApproveEvents() ? "New event" : "Submit new event");
        create.addActionListener(e -> {
            EventFormDialog d = new EventFormDialog(SwingUtilities.getWindowAncestor(this), ctx, actor, null);
            d.setVisible(true);
            refresh();
        });
        JButton details = UIStyle.secondaryButton("Details");
        details.addActionListener(e -> details());
        JButton edit = UIStyle.secondaryButton("Edit");
        edit.addActionListener(e -> {
            Event ev = selected();
            if (ev != null) {
                new EventFormDialog(SwingUtilities.getWindowAncestor(this), ctx, actor, ev).setVisible(true);
                refresh();
            }
        });
        JButton registrants = UIStyle.secondaryButton("Registrants");
        registrants.addActionListener(e -> showRegistrants());
        JButton export = UIStyle.secondaryButton("Export (.csv)");
        export.addActionListener(e -> ExportHelper.exportCsv(this, ctx, model.getEvents(), "events"));
        JButton cancel = UIStyle.dangerButton("Cancel event");
        cancel.addActionListener(e -> cancelSelected());

        JPanel header = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        header.add(statusFilter);
        header.add(create);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(export);
        actions.add(registrants);
        actions.add(details);
        actions.add(edit);
        actions.add(cancel);

        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.add(UIStyle.scroll(table), BorderLayout.CENTER);
        body.add(actions, BorderLayout.SOUTH);
        add(UIStyle.page(title, subtitle, header, body), BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            List<Event> all = ctx.getEventService().getManagedEvents(actor);
            Object filter = statusFilter.getSelectedItem();
            List<Event> shown = new ArrayList<>();
            for (Event e : all) {
                if (!(filter instanceof EventStatus) || e.getStatus() == filter) {
                    shown.add(e);
                }
            }
            model.setEvents(shown);
        } catch (Exception e) {
            UIStyle.showError(this, e);
        }
    }

    private Event selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UIStyle.showInfo(this, "Select an event first.");
            return null;
        }
        return model.getEventAt(table.convertRowIndexToModel(row));
    }

    private void details() {
        Event ev = selected();
        if (ev != null) {
            new EventDetailsDialog(SwingUtilities.getWindowAncestor(this), ctx, actor, ev).setVisible(true);
        }
    }

    private void cancelSelected() {
        Event ev = selected();
        if (ev == null) {
            return;
        }
        String reason = JOptionPane.showInputDialog(this,
                "Cancel \"" + ev.getTitle() + "\"?\nRegistered and saved students will be notified.\n\nReason (optional):",
                "Cancel event", JOptionPane.WARNING_MESSAGE);
        if (reason != null) {
            UIStyle.attempt(this, () -> ctx.getEventService().cancelEvent(actor, ev.getEventId(), reason),
                    "Event cancelled and affected students notified.");
            refresh();
        }
    }

    private void showRegistrants() {
        Event ev = selected();
        if (ev == null) {
            return;
        }
        try {
            List<User> users = ctx.getRegistrationService().getRegistrants(actor, ev.getEventId());
            if (users.isEmpty()) {
                UIStyle.showInfo(this, "No students are registered for \"" + ev.getTitle() + "\" yet.");
                return;
            }
            String[] rows = new String[users.size()];
            for (int i = 0; i < users.size(); i++) {
                rows[i] = (i + 1) + ".  " + users.get(i).getName() + "  <" + users.get(i).getEmail() + ">";
            }
            JList<String> list = new JList<>(rows);
            JScrollPane sp = new JScrollPane(list);
            sp.setPreferredSize(new Dimension(420, 260));
            JOptionPane.showMessageDialog(this, sp, users.size() + " registered for " + ev.getTitle(),
                    JOptionPane.PLAIN_MESSAGE);
        } catch (Exception e) {
            UIStyle.showError(this, e);
        }
    }
}
