package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.model.Notification;
import campuscue.model.User;
import campuscue.util.DateTimeUtil;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** Notifications inbox (reminders, event updates, approvals) with read/unread state. */
public class NotificationPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final User user;
    private final NotificationModel model = new NotificationModel();
    private final JTable table = new JTable(model);
    private final Runnable onChange;

    /** @param onChange called after read state changes (to update the unread counter) */
    public NotificationPanel(AppContext ctx, User user, Runnable onChange) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.user = user;
        this.onChange = onChange;
        UIStyle.styleTable(table);
        table.setRowHeight(34);
        table.getColumnModel().getColumn(0).setPreferredWidth(140);
        table.getColumnModel().getColumn(0).setMaxWidth(170);
        table.getColumnModel().getColumn(1).setPreferredWidth(120);
        table.getColumnModel().getColumn(1).setMaxWidth(140);
        table.getColumnModel().getColumn(2).setPreferredWidth(700);
        DefaultTableCellRenderer bold = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, focus, row, col);
                Notification n = model.rows.get(t.convertRowIndexToModel(row));
                l.setFont(n.isRead() ? UIStyle.BODY : UIStyle.BODY_BOLD);
                l.setForeground(n.isRead() ? UIStyle.MUTED : UIStyle.TEXT);
                l.setToolTipText(n.getMessage());
                l.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return l;
            }
        };
        table.setDefaultRenderer(String.class, bold);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openSelected();
                }
            }
        });

        JButton read = UIStyle.secondaryButton("Mark as read");
        read.addActionListener(e -> markSelected());
        JButton all = UIStyle.primaryButton("Mark all as read");
        all.addActionListener(e -> {
            UIStyle.attempt(this, () -> ctx.getNotificationService().markAllAsRead(user), null);
            refresh();
            onChange.run();
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(read);
        actions.add(all);
        add(UIStyle.page("Notifications", "Reminders, deadline alerts and event updates. Double-click to read in full.",
                actions, UIStyle.scroll(table)), BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            model.setRows(ctx.getNotificationService().getNotifications(user));
        } catch (Exception e) {
            UIStyle.showError(this, e);
        }
    }

    private Notification selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : model.rows.get(table.convertRowIndexToModel(row));
    }

    private void markSelected() {
        Notification n = selected();
        if (n == null) {
            UIStyle.showInfo(this, "Select a notification first.");
            return;
        }
        UIStyle.attempt(this, () -> ctx.getNotificationService().markAsRead(user, n.getNotificationId()), null);
        refresh();
        onChange.run();
    }

    private void openSelected() {
        Notification n = selected();
        if (n == null) {
            return;
        }
        UIStyle.showInfo(this, n.getType().getDisplayName() + " – " + DateTimeUtil.display(n.getTimestamp())
                + "\n\n" + n.getMessage());
        markSelected();
    }

    private static class NotificationModel extends AbstractTableModel {
        private final String[] cols = {"Received", "Type", "Message"};
        private List<Notification> rows = new ArrayList<>();

        void setRows(List<Notification> rows) {
            this.rows = rows;
            fireTableDataChanged();
        }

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
            return String.class;
        }

        @Override
        public Object getValueAt(int r, int c) {
            Notification n = rows.get(r);
            switch (c) {
                case 0:
                    return DateTimeUtil.display(n.getTimestamp());
                case 1:
                    return (n.isRead() ? "" : "• ") + n.getType().getDisplayName();
                default:
                    return n.getMessage();
            }
        }
    }
}
