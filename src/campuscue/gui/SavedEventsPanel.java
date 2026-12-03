package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.model.Event;
import campuscue.model.User;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Bookmarked events (UC04, F07). */
public class SavedEventsPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final User student;
    private final EventTableModel model;
    private final JTable table;

    public SavedEventsPanel(AppContext ctx, User student) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.student = student;
        model = new EventTableModel(ctx, EventTableModel.Column.TITLE, EventTableModel.Column.CATEGORY,
                EventTableModel.Column.DATE, EventTableModel.Column.TIME, EventTableModel.Column.VENUE,
                EventTableModel.Column.SEATS, EventTableModel.Column.DEADLINE, EventTableModel.Column.STATUS);
        table = new JTable(model);
        UIStyle.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(240);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    details();
                }
            }
        });

        JButton details = UIStyle.secondaryButton("View details");
        details.addActionListener(e -> details());
        JButton remove = UIStyle.secondaryButton("Remove");
        remove.addActionListener(e -> {
            Event ev = selected();
            if (ev != null) {
                UIStyle.attempt(this, () -> ctx.getBookmarkService().removeBookmark(student, ev.getEventId()), null);
                refresh();
            }
        });
        JButton register = UIStyle.primaryButton("Register");
        register.addActionListener(e -> {
            Event ev = selected();
            if (ev != null && StudentActions.register(this, ctx, student, ev)) {
                refresh();
            }
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(details);
        actions.add(remove);
        actions.add(register);
        add(UIStyle.page("Saved events", "Events you bookmarked. You'll get an alert 24 hours before registration closes.",
                actions, UIStyle.scroll(table)), BorderLayout.CENTER);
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
            new EventDetailsDialog(SwingUtilities.getWindowAncestor(this), ctx, student, ev).setVisible(true);
            refresh();
        }
    }

    @Override
    public void refresh() {
        model.setEvents(ctx.getBookmarkService().getBookmarkedEvents(student.getUserId()));
    }
}
