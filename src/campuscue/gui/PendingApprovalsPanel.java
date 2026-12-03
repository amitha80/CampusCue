package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.model.Event;
import campuscue.model.User;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Admin approval queue (UC11, F05). */
public class PendingApprovalsPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final User admin;
    private final Runnable onChange;
    private final EventTableModel model;
    private final JTable table;

    public PendingApprovalsPanel(AppContext ctx, User admin, Runnable onChange) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.admin = admin;
        this.onChange = onChange;
        model = new EventTableModel(ctx, EventTableModel.Column.TITLE, EventTableModel.Column.TYPE,
                EventTableModel.Column.CATEGORY, EventTableModel.Column.DATE, EventTableModel.Column.TIME,
                EventTableModel.Column.VENUE, EventTableModel.Column.ORGANISER, EventTableModel.Column.SUBMITTED);
        table = new JTable(model);
        UIStyle.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(240);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    Event ev = selected();
                    if (ev != null) {
                        new EventDetailsDialog(SwingUtilities.getWindowAncestor(PendingApprovalsPanel.this),
                                ctx, admin, ev).setVisible(true);
                    }
                }
            }
        });

        JButton reject = UIStyle.dangerButton("Reject");
        reject.addActionListener(e -> {
            Event ev = selected();
            if (ev == null) {
                return;
            }
            String reason = JOptionPane.showInputDialog(this, "Reason for rejecting \"" + ev.getTitle()
                    + "\" (shown to the organiser):", "Reject event", JOptionPane.QUESTION_MESSAGE);
            if (reason != null) {
                UIStyle.attempt(this, () -> ctx.getEventService().rejectEvent(admin, ev.getEventId(), reason),
                        "Event rejected. The organiser has been notified.");
                changed();
            }
        });
        JButton approve = UIStyle.primaryButton("Approve");
        approve.addActionListener(e -> {
            Event ev = selected();
            if (ev != null && UIStyle.confirm(this, "Approve and publish \"" + ev.getTitle() + "\"?")) {
                UIStyle.attempt(this, () -> ctx.getEventService().approveEvent(admin, ev.getEventId()),
                        "Event approved. It is now visible to students.");
                changed();
            }
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(reject);
        actions.add(approve);
        add(UIStyle.page("Pending approvals", "Submissions from club representatives, oldest first. Double-click to inspect.",
                actions, UIStyle.scroll(table)), BorderLayout.CENTER);
    }

    private void changed() {
        refresh();
        onChange.run();
    }

    private Event selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UIStyle.showInfo(this, "Select a submission first.");
            return null;
        }
        return model.getEventAt(table.convertRowIndexToModel(row));
    }

    @Override
    public void refresh() {
        try {
            model.setEvents(ctx.getEventService().getPendingEvents(admin));
        } catch (Exception e) {
            UIStyle.showError(this, e);
        }
    }
}
