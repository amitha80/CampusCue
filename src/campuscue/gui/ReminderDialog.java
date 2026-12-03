package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.model.Event;
import campuscue.model.User;
import campuscue.util.DateTimeUtil;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.LocalDateTime;
import java.util.List;

/** UC07 – choose a preset or custom reminder time for an event. */
public class ReminderDialog extends JDialog {

    private static final String[] PRESETS = {"1 day before", "3 hours before", "1 hour before",
            "15 minutes before", "In 1 minute (demo)", "Custom time…"};

    private final JComboBox<Event> eventBox;
    private final JComboBox<String> presetBox = new JComboBox<>(PRESETS);
    private final JSpinner custom;
    private boolean saved;

    /** @param fixedEvent the event to remind about, or null to pick from {@code choices} */
    public ReminderDialog(Window owner, AppContext ctx, User student, Event fixedEvent, List<Event> choices) {
        super(owner, "Set reminder", ModalityType.APPLICATION_MODAL);
        eventBox = new JComboBox<>(fixedEvent != null ? new Event[]{fixedEvent} : choices.toArray(new Event[0]));
        eventBox.setEnabled(fixedEvent == null);
        eventBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean sel, boolean focus) {
                super.getListCellRendererComponent(list, value, index, sel, focus);
                if (value instanceof Event) {
                    Event e = (Event) value;
                    setText(e.getTitle() + "  (" + DateTimeUtil.display(e.getStartDateTime()) + ")");
                }
                return this;
            }
        });
        LocalDateTime initial = LocalDateTime.now(ctx.getClock()).plusHours(1).withSecond(0).withNano(0);
        custom = UIStyle.dateTimeSpinner(initial);
        custom.setEnabled(false);
        presetBox.addActionListener(e -> custom.setEnabled(presetBox.getSelectedIndex() == PRESETS.length - 1));
        presetBox.setSelectedIndex(2);

        JPanel form = new JPanel(new GridLayout(0, 1, 4, 4));
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 8, 18));
        form.add(new JLabel("Event"));
        form.add(eventBox);
        form.add(new JLabel("Remind me"));
        form.add(presetBox);
        form.add(new JLabel("Custom date and time"));
        form.add(custom);
        form.add(UIStyle.muted("Reminders pop up while CampusCue is open; missed ones appear at next login."));

        JButton ok = UIStyle.primaryButton("Save reminder");
        JButton cancel = UIStyle.secondaryButton("Cancel");
        cancel.addActionListener(e -> dispose());
        ok.addActionListener(e -> {
            Event ev = (Event) eventBox.getSelectedItem();
            if (ev == null) {
                UIStyle.showInfo(this, "Choose an event first.");
                return;
            }
            LocalDateTime time = computeTime(ev, ctx);
            if (UIStyle.attempt(this, () -> ctx.getReminderService().createReminder(student, ev.getEventId(), time),
                    "Reminder set for " + DateTimeUtil.display(time) + ".")) {
                saved = true;
                dispose();
            }
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(ok);
        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }

    public ReminderDialog(Window owner, AppContext ctx, User student, Event event) {
        this(owner, ctx, student, event, null);
    }

    private LocalDateTime computeTime(Event ev, AppContext ctx) {
        LocalDateTime start = ev.getStartDateTime();
        switch (presetBox.getSelectedIndex()) {
            case 0:
                return start.minusDays(1);
            case 1:
                return start.minusHours(3);
            case 2:
                return start.minusHours(1);
            case 3:
                return start.minusMinutes(15);
            case 4:
                return LocalDateTime.now(ctx.getClock()).plusMinutes(1).withSecond(0).withNano(0);
            default:
                return UIStyle.spinnerValue(custom);
        }
    }

    public boolean isSaved() {
        return saved;
    }
}
