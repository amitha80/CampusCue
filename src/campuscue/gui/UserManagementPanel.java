package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.model.ClubRepresentative;
import campuscue.model.Role;
import campuscue.model.Student;
import campuscue.model.User;
import campuscue.model.UserRegistrationData;
import campuscue.util.DateTimeUtil;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/** Admin user management (UC12): activate/deactivate accounts and create club representatives. */
public class UserManagementPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final User admin;
    private final Model model = new Model();
    private final JTable table = new JTable(model);

    public UserManagementPanel(AppContext ctx, User admin) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.admin = admin;
        UIStyle.styleTable(table);

        JButton activate = UIStyle.primaryButton("Activate");
        activate.addActionListener(e -> setActive(true));
        JButton deactivate = UIStyle.dangerButton("Deactivate");
        deactivate.addActionListener(e -> setActive(false));
        JButton addRep = UIStyle.secondaryButton("Add club representative");
        addRep.addActionListener(e -> addRepresentative());
        JPanel header = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        header.add(addRep);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(deactivate);
        actions.add(activate);
        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.add(UIStyle.scroll(table), BorderLayout.CENTER);
        body.add(actions, BorderLayout.SOUTH);
        add(UIStyle.page("Users", "Club representative sign-ups stay inactive until you activate them.", header, body),
                BorderLayout.CENTER);
    }

    private void setActive(boolean active) {
        int row = table.getSelectedRow();
        if (row < 0) {
            UIStyle.showInfo(this, "Select a user first.");
            return;
        }
        User u = model.rows.get(table.convertRowIndexToModel(row));
        UIStyle.attempt(this, () -> ctx.getUserService().setActive(admin, u.getUserId(), active),
                u.getName() + " is now " + (active ? "active." : "inactive."));
        refresh();
    }

    private void addRepresentative() {
        JTextField name = new JTextField();
        JTextField email = new JTextField();
        JComboBox<campuscue.model.Club> club = new JComboBox<>(
                ctx.getClubService().getClubs().toArray(new campuscue.model.Club[0]));
        JPasswordField password = new JPasswordField();
        JPanel form = new JPanel(new GridLayout(0, 1, 4, 4));
        form.add(new JLabel("Full name"));
        form.add(name);
        form.add(new JLabel("Email (must end " + campuscue.util.AppInfo.EMAIL_DOMAIN + ")"));
        form.add(email);
        form.add(new JLabel("Club"));
        form.add(club);
        form.add(new JLabel("Temporary password (8+ chars, letter and digit)"));
        form.add(password);
        if (JOptionPane.showConfirmDialog(this, form, "Add club representative", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            UIStyle.attempt(this, () -> ctx.getUserService().createClubRepresentative(admin,
                    new UserRegistrationData(name.getText(), email.getText(), new String(password.getPassword()),
                            Role.CLUB_REP, String.valueOf(club.getSelectedItem()), "")),
                    "Club representative account created.");
            refresh();
        }
    }

    @Override
    public void refresh() {
        try {
            model.rows = ctx.getUserService().listUsers(admin);
            model.fireTableDataChanged();
        } catch (Exception e) {
            UIStyle.showError(this, e);
        }
    }

    private static class Model extends AbstractTableModel {
        private final String[] cols = {"ID", "Name", "Email", "Role", "Club / interests", "Status", "Joined"};
        List<User> rows = new ArrayList<>();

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
            User u = rows.get(r);
            switch (c) {
                case 0:
                    return u.getUserId();
                case 1:
                    return u.getName();
                case 2:
                    return u.getEmail();
                case 3:
                    return u.getRole().getDisplayName();
                case 4:
                    if (u instanceof ClubRepresentative) {
                        return ((ClubRepresentative) u).getClubName();
                    }
                    return u instanceof Student ? String.join(", ", ((Student) u).getInterests()) : "";
                case 5:
                    return u.isActive() ? "Active" : "Inactive";
                default:
                    return DateTimeUtil.display(u.getCreatedAt().toLocalDate());
            }
        }
    }
}
