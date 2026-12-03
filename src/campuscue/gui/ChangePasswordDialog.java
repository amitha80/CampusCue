package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;

/** Lets any user change their password (blueprint 13.1: change the default admin password). */
public class ChangePasswordDialog extends JDialog {

    public ChangePasswordDialog(JFrame owner, AppContext ctx, User user) {
        super(owner, "Change password", true);
        JPasswordField current = new JPasswordField(18);
        JPasswordField next = new JPasswordField(18);
        JPasswordField confirm = new JPasswordField(18);
        JPanel form = new JPanel(new GridLayout(0, 1, 4, 4));
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 8, 18));
        form.add(new JLabel("Current password"));
        form.add(current);
        form.add(new JLabel("New password (8+ chars, letter and digit)"));
        form.add(next);
        form.add(new JLabel("Confirm new password"));
        form.add(confirm);

        JButton save = UIStyle.primaryButton("Save");
        JButton cancel = UIStyle.secondaryButton("Cancel");
        cancel.addActionListener(e -> dispose());
        save.addActionListener(e -> {
            String n = new String(next.getPassword());
            if (!n.equals(new String(confirm.getPassword()))) {
                UIStyle.showInfo(this, "The new passwords do not match.");
                return;
            }
            if (UIStyle.attempt(this, () -> ctx.getAuthService().changePassword(user,
                    new String(current.getPassword()), n), "Password changed.")) {
                dispose();
            }
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(save);
        buttons.setBorder(BorderFactory.createEmptyBorder(0, 12, 10, 12));
        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(save);
        pack();
        setLocationRelativeTo(owner);
    }
}
