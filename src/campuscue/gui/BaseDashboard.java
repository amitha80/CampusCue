package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.app.AppController;
import campuscue.model.Notification;
import campuscue.model.NotificationType;
import campuscue.model.User;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Common shell for the three role dashboards: dark sidebar navigation, a top
 * bar with the user and a notification counter, and a {@link CardLayout}
 * content area whose sections are swapped without opening new windows.
 * <p>
 * Subclasses register their sections with {@link #addSection} and finish with
 * {@link #showSection}. Polymorphism: the controller only knows
 * {@code BaseDashboard}; each role supplies different sections.
 */
public abstract class BaseDashboard extends JPanel {

    protected final AppController controller;
    protected final AppContext ctx;
    protected final User user;

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel navList = new JPanel();
    private final Map<String, JComponent> sections = new LinkedHashMap<>();
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final JButton bell;
    private final Consumer<Notification> notificationCallback;
    private String currentSection;

    protected BaseDashboard(AppController controller, User user) {
        super(new BorderLayout());
        this.controller = controller;
        this.ctx = controller.getContext();
        this.user = user;

        bell = UIStyle.secondaryButton("Notifications");
        bell.addActionListener(e -> showSection(notificationsSectionName()));

        add(sidebar(), BorderLayout.WEST);
        JPanel main = new JPanel(new BorderLayout());
        main.add(topBar(), BorderLayout.NORTH);
        content.setBackground(UIStyle.BACKGROUND);
        main.add(content, BorderLayout.CENTER);
        add(main, BorderLayout.CENTER);

        // Callbacks can arrive on the reminder thread: always hop to the EDT.
        notificationCallback = n -> SwingUtilities.invokeLater(() -> onNotification(n));
        ctx.getNotificationService().addNewNotificationCallback(notificationCallback);
    }

    /** Name of the section that lists notifications (the bell opens it). */
    protected String notificationsSectionName() {
        return "Notifications";
    }

    private JComponent sidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(UIStyle.SIDEBAR);
        side.setPreferredSize(new Dimension(220, 0));

        JPanel brand = new JPanel();
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.setOpaque(false);
        brand.setBorder(BorderFactory.createEmptyBorder(22, 22, 22, 16));
        JLabel name = new JLabel("CampusCue");
        name.setFont(new Font(UIStyle.FONT_FAMILY, Font.BOLD, 22));
        name.setForeground(Color.WHITE);
        JLabel role = new JLabel(user.getRole().getDisplayName());
        role.setFont(UIStyle.SMALL);
        role.setForeground(UIStyle.SIDEBAR_MUTED);
        JLabel uni = new JLabel(campuscue.util.AppInfo.UNIVERSITY);
        uni.setFont(UIStyle.SMALL);
        uni.setForeground(UIStyle.SIDEBAR_MUTED);
        brand.add(name);
        brand.add(uni);
        brand.add(javax.swing.Box.createVerticalStrut(6));
        brand.add(role);
        side.add(brand, BorderLayout.NORTH);

        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setOpaque(false);
        side.add(navList, BorderLayout.CENTER);

        JPanel bottom = new JPanel();
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.setOpaque(false);
        bottom.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        JButton password = navButton("Change password");
        password.addActionListener(e -> new ChangePasswordDialog(controller.getFrame(), ctx, user).setVisible(true));
        bottom.add(password);
        side.add(bottom, BorderLayout.SOUTH);
        return side;
    }

    private JComponent topBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(UIStyle.SURFACE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UIStyle.BORDER),
                BorderFactory.createEmptyBorder(10, 24, 10, 20)));
        JLabel summary = UIStyle.muted(user.displayDashboard()); // polymorphic call
        bar.add(summary, BorderLayout.WEST);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        JLabel who = new JLabel(user.getName());
        who.setFont(UIStyle.BODY_BOLD);
        right.add(who);
        right.add(bell);
        JButton logout = UIStyle.goldButton("LOG OUT");
        logout.addActionListener(e -> controller.logout());
        right.add(logout);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JButton navButton(String text) {
        JButton b = new JButton(text);
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setFont(UIStyle.BODY);
        b.setForeground(UIStyle.SIDEBAR_TEXT);
        b.setBackground(UIStyle.SIDEBAR);
        b.setOpaque(true);
        b.setBorder(BorderFactory.createEmptyBorder(11, 24, 11, 12));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!b.getClientProperty("selected").equals(Boolean.TRUE)) {
                    b.setBackground(UIStyle.SIDEBAR_HOVER);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!b.getClientProperty("selected").equals(Boolean.TRUE)) {
                    b.setBackground(UIStyle.SIDEBAR);
                }
            }
        });
        b.putClientProperty("selected", Boolean.FALSE);
        return b;
    }

    protected void addSection(String name, JComponent component) {
        sections.put(name, component);
        content.add(component, name);
        JButton b = navButton(name);
        b.addActionListener(e -> showSection(name));
        navButtons.put(name, b);
        navList.add(b);
    }

    public void showSection(String name) {
        JComponent section = sections.get(name);
        if (section == null) {
            return;
        }
        currentSection = name;
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean selected = entry.getKey().equals(name);
            JButton b = entry.getValue();
            b.putClientProperty("selected", selected);
            b.setBackground(selected ? UIStyle.STRIPE_BLUE : UIStyle.SIDEBAR);
            b.setForeground(selected ? Color.WHITE : UIStyle.SIDEBAR_TEXT);
            b.setBorder(selected
                    ? BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 4, 0, 0, UIStyle.STRIPE_YELLOW),
                    BorderFactory.createEmptyBorder(11, 20, 11, 12))
                    : BorderFactory.createEmptyBorder(11, 24, 11, 12));
            b.setFont(selected ? UIStyle.BODY_BOLD : UIStyle.BODY);
        }
        if (section instanceof Refreshable) {
            ((Refreshable) section).refresh();
        }
        cards.show(content, name);
        refreshBadge();
    }

    /** Reloads every section, e.g. after login processing created notifications. */
    public void refreshAll() {
        for (JComponent c : sections.values()) {
            if (c instanceof Refreshable) {
                ((Refreshable) c).refresh();
            }
        }
        refreshBadge();
    }

    public void refreshBadge() {
        int unread = ctx.getNotificationService().getUnreadCount(user.getUserId());
        bell.setText(unread > 0 ? "Notifications (" + unread + ")" : "Notifications");
        bell.setForeground(unread > 0 ? UIStyle.ACCENT : UIStyle.PRIMARY);
    }

    private void onNotification(Notification n) {
        if (!n.getUserId().equals(user.getUserId())) {
            return;
        }
        refreshBadge();
        JComponent current = sections.get(currentSection);
        if (current instanceof Refreshable) {
            ((Refreshable) current).refresh();
        }
        if (n.getType() == NotificationType.REMINDER || n.getType() == NotificationType.DEADLINE_ALERT) {
            Toast.show(controller.getFrame(), n.getType().getDisplayName(), n.getMessage());
        }
    }

    /** Unsubscribes callbacks and stops timers when leaving the dashboard. */
    public void dispose() {
        ctx.getNotificationService().removeNewNotificationCallback(notificationCallback);
        for (JComponent c : sections.values()) {
            if (c instanceof Disposable) {
                ((Disposable) c).dispose();
            }
        }
    }

    /** Sections holding timers implement this to release them. */
    public interface Disposable {
        void dispose();
    }

    protected static JComponent spacer() {
        return (JComponent) Box.createVerticalStrut(4);
    }
}
