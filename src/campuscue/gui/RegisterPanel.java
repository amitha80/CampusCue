package campuscue.gui;

import campuscue.app.AppController;
import campuscue.model.Club;
import campuscue.model.Role;
import campuscue.model.User;
import campuscue.model.UserRegistrationData;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.Arrays;

/** Self-registration for students and club representatives (F01). */
public class RegisterPanel extends JPanel {

    private final AppController controller;
    private final JTextField nameField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JPasswordField confirmField = new JPasswordField();
    private final JRadioButton studentRadio = new JRadioButton("Student", true);
    private final JRadioButton repRadio = new JRadioButton("Club representative");
    private final JComboBox<Club> clubField = new JComboBox<>();
    private final JTextField interestsField = new JTextField();
    private final JPanel clubRow = new JPanel();
    private final JPanel interestsRow = new JPanel();
    private final JLabel errorLabel = new JLabel(" ");

    public RegisterPanel(AppController controller) {
        super(new GridLayout(1, 2));
        this.controller = controller;
        add(LoginPanel.brandPanel());
        add(form());
        updateRoleFields();
    }

    private JComponent form() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(UIStyle.BACKGROUND);
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(UIStyle.SURFACE);
        form.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UIStyle.BORDER),
                BorderFactory.createEmptyBorder(26, 34, 26, 34)));

        JLabel title = UIStyle.title("Create your account");
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(title);
        JLabel sub = UIStyle.muted("Passwords need 8+ characters with a letter and a digit.");
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(sub);
        form.add(Box.createVerticalStrut(16));

        JPanel roles = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        roles.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        for (JRadioButton rb : Arrays.asList(studentRadio, repRadio)) {
            rb.setOpaque(false);
            rb.setFont(UIStyle.BODY);
            group.add(rb);
            roles.add(rb);
            roles.add(Box.createHorizontalStrut(14));
            rb.addActionListener(e -> updateRoleFields());
        }
        LoginPanel.addField(form, "I am a", roles);
        LoginPanel.addField(form, "Full name", nameField);
        LoginPanel.addField(form, "University email (…" + campuscue.util.AppInfo.EMAIL_DOMAIN + ")", emailField);
        LoginPanel.addField(form, "Password", passwordField);
        LoginPanel.addField(form, "Confirm password", confirmField);

        for (Club c : controller.getContext().getClubService().getClubs()) {
            clubField.addItem(c);
        }
        setupRow(clubRow, "Your club", clubField, "Club accounts are activated by an administrator.");
        setupRow(interestsRow, "Interests (optional)", interestsField, "e.g. ai; music; sports – used for recommendations");
        form.add(clubRow);
        form.add(interestsRow);

        errorLabel.setForeground(UIStyle.DANGER);
        errorLabel.setFont(UIStyle.SMALL);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(errorLabel);
        form.add(Box.createVerticalStrut(8));

        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
        buttons.setOpaque(false);
        JButton back = UIStyle.secondaryButton("Back to sign in");
        back.addActionListener(e -> controller.showLogin());
        JButton create = UIStyle.primaryButton("Create account");
        create.addActionListener(e -> doRegister());
        buttons.add(back);
        buttons.add(create);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        form.add(buttons);
        form.setPreferredSize(new Dimension(420, form.getPreferredSize().height));
        outer.add(form);
        return outer;
    }

    private void setupRow(JPanel row, String label, JComponent field, String hint) {
        row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        LoginPanel.addField(row, label, field);
        JLabel h = UIStyle.muted(hint);
        h.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.remove(row.getComponentCount() - 1); // tighten spacing before the hint
        row.add(h);
        row.add(Box.createVerticalStrut(10));
    }

    private void updateRoleFields() {
        clubRow.setVisible(repRadio.isSelected());
        interestsRow.setVisible(studentRadio.isSelected());
        revalidate();
    }

    private void doRegister() {
        String pw = new String(passwordField.getPassword());
        if (!pw.equals(new String(confirmField.getPassword()))) {
            errorLabel.setText("Passwords do not match.");
            return;
        }
        Role role = repRadio.isSelected() ? Role.CLUB_REP : Role.STUDENT;
        UserRegistrationData data = new UserRegistrationData(nameField.getText(), emailField.getText(), pw, role,
                clubField.getSelectedItem() == null ? "" : clubField.getSelectedItem().toString(),
                interestsField.getText());
        try {
            User user = controller.getContext().getAuthService().register(data);
            if (user.isActive()) {
                UIStyle.showInfo(this, "Account created. You can now sign in as " + user.getEmail() + ".");
            } else {
                UIStyle.showInfo(this, "Account created. An administrator must activate your club "
                        + "representative account before you can sign in.");
            }
            controller.showLogin();
        } catch (Exception e) {
            errorLabel.setText(e.getMessage());
            if (!(e instanceof campuscue.exceptions.ValidationException)) {
                UIStyle.showError(this, e);
            }
        }
    }
}
