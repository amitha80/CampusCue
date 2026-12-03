package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.model.Event;
import campuscue.model.EventStatus;
import campuscue.model.Role;
import campuscue.model.User;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Admin home: platform numbers and a registration overview of live events. */
public class AdminOverviewPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final User admin;
    private final JLabel pending = value();
    private final JLabel live = value();
    private final JLabel registrations = value();
    private final JLabel students = value();
    private final JLabel inactive = value();
    private final EventTableModel model;

    public AdminOverviewPanel(AppContext ctx, User admin, Runnable openPending) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.admin = admin;
        JPanel stats = new JPanel(new GridLayout(1, 5, 12, 0));
        stats.setOpaque(false);
        stats.add(card("Pending approvals", pending, UIStyle.WARNING_BG));
        stats.add(card("Live upcoming events", live, UIStyle.INFO_BG));
        stats.add(card("Active registrations", registrations, UIStyle.SUCCESS_BG));
        stats.add(card("Students", students, null));
        stats.add(card("Inactive accounts", inactive, null));

        model = new EventTableModel(ctx, EventTableModel.Column.TITLE, EventTableModel.Column.DATE,
                EventTableModel.Column.ORGANISER, EventTableModel.Column.SEATS, EventTableModel.Column.DEADLINE,
                EventTableModel.Column.STARTS_IN);
        JTable table = new JTable(model);
        UIStyle.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(260);
        JPanel overview = UIStyle.card();
        overview.add(UIStyle.heading("Registration overview – live events"), BorderLayout.NORTH);
        overview.add(UIStyle.scroll(table), BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(stats, BorderLayout.NORTH);
        body.add(overview, BorderLayout.CENTER);
        JButton review = UIStyle.primaryButton("Review pending submissions");
        review.addActionListener(e -> openPending.run());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(review);
        add(UIStyle.page("Administration", "Keep the CampusCue catalogue accurate and trusted.", actions, body),
                BorderLayout.CENTER);
    }

    private static JLabel value() {
        JLabel l = new JLabel("0");
        l.setFont(UIStyle.STAT);
        l.setForeground(UIStyle.PRIMARY_DARK);
        return l;
    }

    private static JPanel card(String label, JLabel value, java.awt.Color tint) {
        JPanel c = tint == null ? UIStyle.card() : UIStyle.tintedCard(tint);
        c.add(UIStyle.muted(label.toUpperCase()), BorderLayout.NORTH);
        c.add(value, BorderLayout.CENTER);
        return c;
    }

    @Override
    public void refresh() {
        try {
            LocalDateTime now = LocalDateTime.now(ctx.getClock());
            List<Event> all = ctx.getEventService().getAllEvents(admin);
            int pendingCount = 0;
            List<Event> liveEvents = new ArrayList<>();
            for (Event e : all) {
                if (e.getStatus() == EventStatus.PENDING) {
                    pendingCount++;
                } else if (e.getStatus() == EventStatus.APPROVED && e.isUpcoming(now)) {
                    liveEvents.add(e);
                }
            }
            liveEvents.sort((a, b) -> a.getStartDateTime().compareTo(b.getStartDateTime()));
            int regs = 0;
            Map<String, Integer> counts = ctx.getRegistrationService().getRegistrationCounts();
            for (Event e : liveEvents) {
                regs += counts.getOrDefault(e.getEventId(), 0);
            }
            int studentCount = 0;
            int inactiveCount = 0;
            for (User u : ctx.getUserService().listUsers(admin)) {
                if (u.getRole() == Role.STUDENT) {
                    studentCount++;
                }
                if (!u.isActive()) {
                    inactiveCount++;
                }
            }
            pending.setText(String.valueOf(pendingCount));
            pending.setForeground(pendingCount > 0 ? UIStyle.ACCENT : UIStyle.PRIMARY_DARK);
            live.setText(String.valueOf(liveEvents.size()));
            registrations.setText(String.valueOf(regs));
            students.setText(String.valueOf(studentCount));
            inactive.setText(String.valueOf(inactiveCount));
            model.setEvents(liveEvents);
        } catch (Exception e) {
            UIStyle.showError(this, e);
        }
    }
}
