package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.interfaces.EventRecommendationStrategy;
import campuscue.model.Event;
import campuscue.model.EventConflict;
import campuscue.model.EventStatus;
import campuscue.model.Student;
import campuscue.util.DateTimeUtil;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDateTime;
import java.util.List;

/** Student home: key numbers, next event countdown, conflicts and recommendations (F11, F13, F14). */
public class StudentHomePanel extends JPanel implements Refreshable, BaseDashboard.Disposable {

    private final AppContext ctx;
    private final Student student;
    private final JLabel registeredCount = statValue();
    private final JLabel weekCount = statValue();
    private final JLabel savedCount = statValue();
    private final JLabel remindersCount = statValue();
    private final JLabel nextTitle = UIStyle.heading("");
    private final JLabel nextMeta = UIStyle.muted("");
    private final JLabel nextCountdown = new JLabel();
    private final JLabel conflictLabel = new JLabel();
    private final DefaultListModel<Event> recModel = new DefaultListModel<>();
    private final JList<Event> recList = new JList<>(recModel);
    private final JComboBox<EventRecommendationStrategy> strategyBox;
    private final Timer timer;
    private Event nextEvent;

    public StudentHomePanel(AppContext ctx, Student student, Runnable openExplore) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.student = student;

        JPanel stats = new JPanel(new GridLayout(1, 4, 12, 0));
        stats.setOpaque(false);
        stats.add(statCard("Upcoming registrations", registeredCount, UIStyle.INFO_BG));
        stats.add(statCard("Registered this week", weekCount, UIStyle.SUCCESS_BG));
        stats.add(statCard("Saved events", savedCount, UIStyle.WARNING_BG));
        stats.add(statCard("Active reminders", remindersCount, null));

        JPanel next = UIStyle.card();
        next.add(UIStyle.muted("YOUR NEXT EVENT"), BorderLayout.NORTH);
        JPanel nextText = new JPanel(new GridLayout(2, 1));
        nextText.setOpaque(false);
        nextText.add(nextTitle);
        nextText.add(nextMeta);
        next.add(nextText, BorderLayout.CENTER);
        nextCountdown.setFont(UIStyle.STAT);
        nextCountdown.setForeground(UIStyle.ACCENT);
        next.add(nextCountdown, BorderLayout.EAST);
        next.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (nextEvent != null) {
                    showDetails(nextEvent);
                }
            }
        });

        conflictLabel.setOpaque(true);
        conflictLabel.setBackground(UIStyle.WARNING_BG);
        conflictLabel.setForeground(UIStyle.WARNING);
        conflictLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, UIStyle.WARNING),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));

        strategyBox = new JComboBox<>(ctx.getRecommendationService().getAvailableStrategies()
                .toArray(new EventRecommendationStrategy[0]));
        strategyBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean s, boolean f) {
                super.getListCellRendererComponent(list, value, index, s, f);
                if (value instanceof EventRecommendationStrategy) {
                    setText(((EventRecommendationStrategy) value).getName());
                }
                return this;
            }
        });
        strategyBox.addActionListener(e -> {
            ctx.getRecommendationService().setStrategy((EventRecommendationStrategy) strategyBox.getSelectedItem());
            loadRecommendations();
        });
        recList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean s, boolean f) {
                super.getListCellRendererComponent(list, value, index, s, f);
                Event e = (Event) value;
                setText("<html><b>" + Toast.escape(e.getTitle()) + "</b><br><span style='color:#666666'>"
                        + e.getCategory() + " • " + DateTimeUtil.display(e.getStartDateTime()) + " • "
                        + Toast.escape(e.getVenue()) + "</span></html>");
                setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
                return this;
            }
        });
        recList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && recList.getSelectedValue() != null) {
                    showDetails(recList.getSelectedValue());
                }
            }
        });
        JButton interests = UIStyle.secondaryButton("Edit interests");
        interests.addActionListener(e -> editInterests());
        JButton explore = UIStyle.primaryButton("Explore all events");
        explore.addActionListener(e -> openExplore.run());

        JPanel recHeader = new JPanel(new BorderLayout());
        recHeader.setOpaque(false);
        recHeader.add(UIStyle.heading("Recommended for you"), BorderLayout.WEST);
        JPanel recControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        recControls.setOpaque(false);
        recControls.add(UIStyle.muted("Strategy"));
        recControls.add(strategyBox);
        recControls.add(interests);
        recHeader.add(recControls, BorderLayout.EAST);
        JPanel rec = UIStyle.card();
        rec.add(recHeader, BorderLayout.NORTH);
        rec.add(UIStyle.scroll(recList), BorderLayout.CENTER);

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(stats, BorderLayout.NORTH);
        top.add(next, BorderLayout.CENTER);
        top.add(conflictLabel, BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(top, BorderLayout.NORTH);
        body.add(rec, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(explore);
        add(UIStyle.page("Hi, " + student.getName().split(" ")[0] + "!",
                "Your campus. Your opportunities. Never miss a moment.", actions, body), BorderLayout.CENTER);

        timer = new Timer(1000, e -> updateCountdown());
        timer.start();
    }

    private static JLabel statValue() {
        JLabel l = new JLabel("0");
        l.setFont(UIStyle.STAT);
        l.setForeground(UIStyle.PRIMARY_DARK);
        return l;
    }

    private JPanel statCard(String label, JLabel value, java.awt.Color tint) {
        JPanel card = tint == null ? UIStyle.card() : UIStyle.tintedCard(tint);
        card.add(UIStyle.muted(label.toUpperCase()), BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refresh() {
        LocalDateTime now = LocalDateTime.now(ctx.getClock());
        List<Event> registered = ctx.getRegistrationService().getRegisteredEvents(student.getUserId());
        int upcoming = 0;
        int week = 0;
        nextEvent = null;
        for (Event e : registered) {
            if (e.getStatus() == EventStatus.CANCELLED || !e.isUpcoming(now)) {
                continue;
            }
            upcoming++;
            if (!e.getStartDateTime().isAfter(now.plusDays(7))) {
                week++;
            }
            if (nextEvent == null) {
                nextEvent = e; // list is sorted by start time
            }
        }
        registeredCount.setText(String.valueOf(upcoming));
        weekCount.setText(String.valueOf(week));
        savedCount.setText(String.valueOf(ctx.getBookmarkService().getBookmarkedEvents(student.getUserId()).size()));
        remindersCount.setText(String.valueOf(ctx.getReminderService().getPendingCount(student.getUserId())));
        if (nextEvent != null) {
            nextTitle.setText(nextEvent.getTitle());
            nextMeta.setText(DateTimeUtil.display(nextEvent.getStartDateTime()) + "  •  " + nextEvent.getVenue()
                    + "   (click for details)");
        } else {
            nextTitle.setText("No upcoming registrations yet");
            nextMeta.setText("Explore events and register to see them here.");
        }
        updateCountdown();

        List<EventConflict> conflicts = ctx.getCalendarService().checkConflicts(student.getUserId());
        conflictLabel.setVisible(!conflicts.isEmpty());
        if (!conflicts.isEmpty()) {
            conflictLabel.setText("<html><b>Heads up:</b> " + Toast.escape(conflicts.get(0).describe())
                    + (conflicts.size() > 1 ? " (+" + (conflicts.size() - 1) + " more – see My calendar)" : "") + "</html>");
        }
        loadRecommendations();
    }

    private void updateCountdown() {
        nextCountdown.setText(nextEvent == null ? ""
                : DateTimeUtil.countdown(LocalDateTime.now(ctx.getClock()), nextEvent.getStartDateTime()));
    }

    private void loadRecommendations() {
        recModel.clear();
        for (Event e : ctx.getRecommendationService().recommend(student, 6)) {
            recModel.addElement(e);
        }
    }

    private void showDetails(Event e) {
        new EventDetailsDialog(SwingUtilities.getWindowAncestor(this), ctx, student, e).setVisible(true);
        refresh();
    }

    private void editInterests() {
        String value = (String) JOptionPane.showInputDialog(this,
                "Your interests, separated by ';' (e.g. ai; music; sports):", "Edit interests",
                JOptionPane.PLAIN_MESSAGE, null, null, String.join("; ", student.getInterests()));
        if (value != null) {
            UIStyle.attempt(this, () -> ctx.getAuthService().updateInterests(student, value), null);
            loadRecommendations();
        }
    }

    @Override
    public void dispose() {
        timer.stop();
    }
}
