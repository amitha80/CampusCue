package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.model.Event;
import campuscue.model.EventStatus;
import campuscue.model.EventUpdate;
import campuscue.model.Student;
import campuscue.model.User;
import campuscue.util.DateTimeUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * UC03 – full event details with live countdown (F11), availability and the
 * student actions: save, register/cancel, reminder and calendar export.
 */
public class EventDetailsDialog extends JDialog {

    private final AppContext ctx;
    private final User viewer;
    private final Event event;
    private final JLabel countdown = new JLabel();
    private final JLabel seats = new JLabel();
    private final JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private final Timer timer;

    public EventDetailsDialog(Window owner, AppContext ctx, User viewer, Event event) {
        super(owner, event.getTitle(), ModalityType.APPLICATION_MODAL);
        this.ctx = ctx;
        this.viewer = viewer;
        this.event = event;

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(UIStyle.SURFACE);
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 16, 24));

        JPanel head = new JPanel(new BorderLayout(0, 4));
        head.setOpaque(false);
        head.add(UIStyle.title(event.getTitle()), BorderLayout.NORTH);
        JLabel status = new JLabel(event.getEventType().getDisplayName() + "  •  " + event.getCategory()
                + "  •  " + event.getStatus() + "  •  by " + ctx.getEventService().getOrganiserName(event));
        status.setFont(UIStyle.BODY_BOLD);
        status.setForeground(UIStyle.statusColor(event.getStatus().name()));
        head.add(status, BorderLayout.SOUTH);
        root.add(head, BorderLayout.NORTH);

        JPanel stats = new JPanel(new GridLayout(1, 3, 10, 0));
        stats.setOpaque(false);
        stats.add(stat("Starts in", countdown));
        stats.add(stat("Seats", seats));
        stats.add(stat("Register by", new JLabel(DateTimeUtil.display(event.getRegistrationDeadline()))));

        StringBuilder text = new StringBuilder(event.displayDetails()); // polymorphic
        if (!event.getDescription().isEmpty()) {
            text.append('\n').append(event.getDescription()).append('\n');
        }
        if (!event.getAdminNote().isEmpty()) {
            text.append("\nNote from administrator: ").append(event.getAdminNote()).append('\n');
        }
        if (ctx.getEventService().canManage(viewer, event)) {
            List<EventUpdate> history = ctx.getEventService().getHistory(event.getEventId());
            if (!history.isEmpty()) {
                text.append("\nHistory:\n");
                for (EventUpdate u : history) {
                    text.append("  ").append(DateTimeUtil.display(u.getUpdatedAt())).append("  ")
                            .append(u.getUpdateType()).append(u.getNewValue().isEmpty() ? "" : " → " + u.getNewValue())
                            .append('\n');
                }
            }
        }
        JTextArea area = new JTextArea(text.toString());
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(UIStyle.BODY);
        area.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        area.setCaretPosition(0);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(stats, BorderLayout.NORTH);
        center.add(UIStyle.scroll(area), BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);

        actions.setOpaque(false);
        root.add(actions, BorderLayout.SOUTH);
        setContentPane(root);

        timer = new Timer(1000, e -> updateLive());
        timer.start();
        rebuildActions();
        updateLive();
        setSize(new Dimension(780, 560));
        setLocationRelativeTo(owner);
    }

    private JPanel stat(String label, JLabel value) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setBackground(UIStyle.INFO_BG);
        p.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        p.add(UIStyle.muted(label), BorderLayout.NORTH);
        value.setFont(UIStyle.H2);
        value.setForeground(UIStyle.PRIMARY_DARK);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    private void updateLive() {
        LocalDateTime now = LocalDateTime.now(ctx.getClock());
        countdown.setText(event.getStatus() == EventStatus.CANCELLED ? "Cancelled"
                : DateTimeUtil.countdown(now, event.getStartDateTime()));
        int taken = ctx.getRegistrationService().countActive(event.getEventId());
        int left = Math.max(0, event.getCapacity() - taken);
        seats.setText(left == 0 ? "Full (" + taken + ")" : left + " of " + event.getCapacity() + " left");
    }

    private void rebuildActions() {
        actions.removeAll();
        if (viewer instanceof Student && event.getStatus() == EventStatus.APPROVED) {
            String sid = viewer.getUserId();
            boolean saved = ctx.getBookmarkService().isBookmarked(sid, event.getEventId());
            boolean registered = ctx.getRegistrationService().isRegistered(sid, event.getEventId());

            JButton save = UIStyle.secondaryButton(saved ? "Remove from saved" : "Save");
            save.addActionListener(e -> {
                if (saved) {
                    UIStyle.attempt(this, () -> ctx.getBookmarkService().removeBookmark(viewer, event.getEventId()), null);
                } else {
                    UIStyle.attempt(this, () -> ctx.getBookmarkService().addBookmark(viewer, event.getEventId()),
                            "Saved to your events.");
                }
                rebuildActions();
            });
            JButton reminder = UIStyle.secondaryButton("Set reminder");
            reminder.addActionListener(e -> new ReminderDialog(this, ctx, viewer, event).setVisible(true));
            JButton ics = UIStyle.secondaryButton("Add to calendar (.ics)");
            ics.addActionListener(e -> ExportHelper.exportIcs(this, ctx, Collections.singletonList(event),
                    event.getTitle().replaceAll("[^A-Za-z0-9]+", "_")));
            JButton register;
            if (registered) {
                register = UIStyle.dangerButton("Cancel registration");
                register.addActionListener(e -> {
                    if (UIStyle.confirm(this, "Cancel your registration for \"" + event.getTitle() + "\"?")) {
                        UIStyle.attempt(this, () -> ctx.getRegistrationService().cancel(viewer, event.getEventId()),
                                "Registration cancelled. Your seat has been released.");
                        rebuildActions();
                        updateLive();
                    }
                });
            } else {
                register = UIStyle.primaryButton("Register");
                register.addActionListener(e -> {
                    if (StudentActions.register(this, ctx, viewer, event)) {
                        rebuildActions();
                        updateLive();
                    }
                });
            }
            actions.add(ics);
            actions.add(reminder);
            actions.add(save);
            actions.add(register);
        }
        JButton close = UIStyle.secondaryButton("Close");
        close.addActionListener(e -> dispose());
        actions.add(close);
        actions.revalidate();
        actions.repaint();
    }

    @Override
    public void dispose() {
        timer.stop();
        super.dispose();
    }
}
