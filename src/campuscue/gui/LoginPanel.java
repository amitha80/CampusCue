package campuscue.gui;

import campuscue.app.AppController;
import campuscue.exceptions.AuthenticationException;
import campuscue.util.AppInfo;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;

/** UC01 – the sign-in screen (blueprint names it LoginFrame; it is a panel inside the single frame). */
public class LoginPanel extends JPanel {

    private final AppController controller;
    private final JTextField emailField = new JTextField(22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JLabel errorLabel = new JLabel(" ");

    public LoginPanel(AppController controller) {
        // Same layout as the BPDC Tele-Clinic login: campus photo on top, centred sign-in card below.
        super(new BorderLayout());
        this.controller = controller;
        add(UIStyle.campusBanner(230), BorderLayout.NORTH);
        add(formPanel(), BorderLayout.CENTER);
    }

    /** Left half: gradient brand panel with the tagline. Reused by the register screen. */
    static JComponent brandPanel() {
        JPanel brand = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, UIStyle.PRIMARY_DARK, getWidth(), getHeight(), UIStyle.STRIPE_BLUE));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 25));
                g2.fillOval(getWidth() - 220, -80, 320, 320);
                g2.fillOval(-120, getHeight() - 200, 300, 300);
            }
        };
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel name = new JLabel("CampusCue");
        name.setFont(new Font(UIStyle.FONT_FAMILY, Font.BOLD, 44));
        name.setForeground(Color.WHITE);
        JLabel crest = UIStyle.logo(96);
        text.add(crest);
        text.add(Box.createVerticalStrut(14));
        JLabel uni = new JLabel(AppInfo.UNIVERSITY.toUpperCase());
        uni.setFont(new Font(UIStyle.FONT_FAMILY, Font.BOLD, 13));
        uni.setForeground(UIStyle.STRIPE_YELLOW);
        uni.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8)); // room for the last bold letter
        JLabel tagline = new JLabel("Your campus. Your opportunities. Never miss a moment.");
        tagline.setFont(new Font(UIStyle.FONT_FAMILY, Font.PLAIN, 16));
        tagline.setForeground(UIStyle.SIDEBAR_TEXT);
        text.add(uni);
        text.add(Box.createVerticalStrut(4));
        text.add(name);
        text.add(Box.createVerticalStrut(8));
        text.add(tagline);
        text.add(Box.createVerticalStrut(34));
        for (String f : new String[]{"Discover events from every club and association",
                "Save, register and see it all in your calendar",
                "Reminders and deadline alerts so you never miss out",
                "Clubs submit events – admins keep the catalogue trusted"}) {
            JLabel l = new JLabel("•   " + f);
            l.setFont(new Font(UIStyle.FONT_FAMILY, Font.PLAIN, 14));
            l.setForeground(Color.WHITE);
            l.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
            text.add(l);
        }
        brand.add(text);
        return brand;
    }

    private JComponent formPanel() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(UIStyle.BACKGROUND);
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(UIStyle.SURFACE);
        form.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UIStyle.BORDER),
                BorderFactory.createEmptyBorder(32, 36, 32, 36)));

        JPanel brandRow = new JPanel(new BorderLayout(14, 0));
        brandRow.setOpaque(false);
        brandRow.add(UIStyle.logo(64), BorderLayout.WEST);
        JPanel names = new JPanel(new GridLayout(2, 1));
        names.setOpaque(false);
        JLabel appName = UIStyle.title("CampusCue Login");
        names.add(appName);
        names.add(UIStyle.muted(AppInfo.UNIVERSITY));
        brandRow.add(names, BorderLayout.CENTER);
        brandRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        JLabel title = new JLabel(" ");
        JLabel sub = UIStyle.muted("Your campus. Your opportunities. Never miss a moment.");
        sub.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8)); // room for the last letter
        form.add(brandRow);
        brandRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        title.setFont(UIStyle.SMALL);
        errorLabel.setForeground(UIStyle.DANGER);
        errorLabel.setFont(UIStyle.SMALL);

        JButton signIn = UIStyle.primaryButton("Sign in");
        signIn.addActionListener(e -> doLogin());
        passwordField.addActionListener(e -> doLogin());
        emailField.addActionListener(e -> passwordField.requestFocusInWindow());
        JButton register = UIStyle.flatButton("New here? Create an account", UIStyle.SURFACE, UIStyle.PRIMARY);
        register.addActionListener(e -> controller.showRegister());

        for (JComponent c : new JComponent[]{title, sub}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            form.add(c);
        }
        form.add(Box.createVerticalStrut(24));
        addField(form, "Email", emailField);
        addField(form, "Password", passwordField);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(errorLabel);
        form.add(Box.createVerticalStrut(10));
        signIn.setAlignmentX(Component.LEFT_ALIGNMENT);
        signIn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        form.add(signIn);
        form.add(Box.createVerticalStrut(8));
        register.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(register);
        form.setPreferredSize(new Dimension(420, form.getPreferredSize().height));
        outer.add(form);
        return outer;
    }

    static void addField(JPanel form, String label, JComponent field) {
        JLabel l = new JLabel(label);
        l.setFont(UIStyle.BODY_BOLD);
        l.setForeground(UIStyle.TEXT);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        field.setPreferredSize(new Dimension(300, 34));
        field.setFont(UIStyle.BODY);
        form.add(l);
        form.add(Box.createVerticalStrut(4));
        form.add(field);
        form.add(Box.createVerticalStrut(12));
    }

    private void doLogin() {
        try {
            controller.login(emailField.getText(), new String(passwordField.getPassword()));
        } catch (AuthenticationException e) {
            errorLabel.setText(e.getMessage());
            passwordField.setText("");
        } catch (RuntimeException e) {
            UIStyle.showError(this, e);
        }
    }

    @Override
    public void addNotify() {
        super.addNotify();
        emailField.requestFocusInWindow();
    }

    /** Layout helper used by RegisterPanel. */
    static JPanel wrap(JComponent c) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(c);
        return p;
    }
}
