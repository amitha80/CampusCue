package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.model.ClubEvent;
import campuscue.model.ClubRepresentative;
import campuscue.model.Conference;
import campuscue.model.Event;
import campuscue.model.EventCategories;
import campuscue.model.EventStatus;
import campuscue.model.EventType;
import campuscue.model.User;
import campuscue.model.Workshop;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Create or edit an event (UC09, UC10, UC12). The type-specific fields switch
 * with a {@link CardLayout}; the {@code EventFactory} (via the service's
 * draft) creates the right subclass.
 */
public class EventFormDialog extends JDialog {

    private final AppContext ctx;
    private final User actor;
    private final Event existing;
    private boolean saved;

    private final JComboBox<EventType> typeBox = new JComboBox<>(EventType.values());
    private final JTextField title = new JTextField(28);
    private final JComboBox<String> category = new JComboBox<>(EventCategories.ALL.toArray(new String[0]));
    private final JTextArea description = new JTextArea(4, 28);
    private final JSpinner date;
    private final JSpinner start;
    private final JSpinner end;
    private final JTextField venue = new JTextField(28);
    private final JSpinner capacity = new JSpinner(new SpinnerNumberModel(50, 1, 10_000, 5));
    private final JSpinner deadline;
    private final JTextField instructor = new JTextField(20);
    private final JTextField duration = new JTextField(20);
    private final JTextField speaker = new JTextField(20);
    private final JTextField conferenceType = new JTextField(20);
    private final JTextField clubName = new JTextField(20);
    private final JTextField activityType = new JTextField(20);
    private final CardLayout typeCards = new CardLayout();
    private final JPanel typePanel = new JPanel(typeCards);

    public EventFormDialog(Window owner, AppContext ctx, User actor, Event existing) {
        super(owner, existing == null ? "Submit new event" : "Edit event", ModalityType.APPLICATION_MODAL);
        this.ctx = ctx;
        this.actor = actor;
        this.existing = existing;

        LocalDateTime base = LocalDateTime.now(ctx.getClock()).plusDays(7).withHour(10).withMinute(0).withSecond(0).withNano(0);
        date = UIStyle.dateSpinner(base);
        start = UIStyle.timeSpinner(base);
        end = UIStyle.timeSpinner(base.plusHours(2));
        deadline = UIStyle.dateTimeSpinner(base.minusDays(1).withHour(23).withMinute(59));
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setFont(UIStyle.BODY);

        typePanel.setOpaque(false);
        typePanel.add(pair("Instructor *", instructor, "Format / duration", duration), EventType.WORKSHOP.name());
        typePanel.add(pair("Speaker *", speaker, "Format (keynote, panel…)", conferenceType), EventType.CONFERENCE.name());
        typePanel.add(pair("Club name *", clubName, "Activity type", activityType), EventType.CLUB_EVENT.name());
        typeBox.addActionListener(e -> typeCards.show(typePanel, ((EventType) typeBox.getSelectedItem()).name()));
        if (actor instanceof ClubRepresentative) {
            clubName.setText(((ClubRepresentative) actor).getClubName());
        }

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        int row = 0;
        if (existing != null && existing.getStatus() == EventStatus.REJECTED && !existing.getAdminNote().isEmpty()) {
            JLabel note = new JLabel("<html><b>Rejected:</b> " + Toast.escape(existing.getAdminNote())
                    + "<br>Saving your changes resubmits the event for approval.</html>");
            note.setForeground(UIStyle.DANGER);
            addRow(form, row++, null, note);
        } else if (existing != null && existing.getStatus() == EventStatus.APPROVED) {
            addRow(form, row++, null, UIStyle.muted(
                    "This event is live. Registered and saved students will be notified of schedule/venue changes."));
        }
        addRow(form, row++, "Event type", typeBox);
        addRow(form, row++, "Title *", title);
        addRow(form, row++, "Category *", category);
        JScrollPane descScroll = new JScrollPane(description);
        descScroll.setPreferredSize(new Dimension(320, 80));
        addRow(form, row++, "Description", descScroll);
        JPanel when = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        when.add(date);
        when.add(new JLabel("from"));
        when.add(start);
        when.add(new JLabel("to"));
        when.add(end);
        addRow(form, row++, "Date and time *", when);
        addRow(form, row++, "Venue *", venue);
        addRow(form, row++, "Capacity *", capacity);
        addRow(form, row++, "Registration deadline *", deadline);
        addRow(form, row++, null, typePanel);

        if (existing != null) {
            load(existing);
            typeBox.setEnabled(false);
        }
        typeCards.show(typePanel, ((EventType) typeBox.getSelectedItem()).name());

        JButton save = UIStyle.primaryButton(existing == null
                ? (actor.canApproveEvents() ? "Publish event" : "Submit for approval") : "Save changes");
        save.addActionListener(e -> save());
        JButton cancel = UIStyle.secondaryButton("Cancel");
        cancel.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.setBorder(BorderFactory.createEmptyBorder(0, 12, 10, 12));
        buttons.add(cancel);
        buttons.add(save);

        getContentPane().add(new JScrollPane(form), BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        pack();
        setSize(Math.max(getWidth(), 640), Math.min(getHeight(), 720));
        setLocationRelativeTo(owner);
    }

    private JPanel pair(String l1, JTextField f1, String l2, JTextField f2) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        addRow(p, 0, l1, f1);
        addRow(p, 1, l2, f2);
        return p;
    }

    private static void addRow(JPanel panel, int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(5, 0, 5, 10);
        c.anchor = GridBagConstraints.WEST;
        if (label != null) {
            c.gridx = 0;
            JLabel l = new JLabel(label);
            l.setFont(UIStyle.BODY_BOLD);
            panel.add(l, c);
            c.gridx = 1;
        } else {
            c.gridx = 0;
            c.gridwidth = 2;
        }
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        panel.add(field, c);
    }

    private void load(Event e) {
        typeBox.setSelectedItem(e.getEventType());
        title.setText(e.getTitle());
        category.setSelectedItem(e.getCategory());
        description.setText(e.getDescription());
        date.setValue(campuscue.util.DateTimeUtil.toDate(e.getStartDateTime()));
        start.setValue(campuscue.util.DateTimeUtil.toDate(e.getStartDateTime()));
        end.setValue(campuscue.util.DateTimeUtil.toDate(e.getEndDateTime()));
        venue.setText(e.getVenue());
        capacity.setValue(e.getCapacity());
        deadline.setValue(campuscue.util.DateTimeUtil.toDate(e.getRegistrationDeadline()));
        if (e instanceof Workshop) {
            instructor.setText(((Workshop) e).getInstructor());
            duration.setText(((Workshop) e).getDuration());
        } else if (e instanceof Conference) {
            speaker.setText(((Conference) e).getSpeaker());
            conferenceType.setText(((Conference) e).getConferenceType());
        } else if (e instanceof ClubEvent) {
            clubName.setText(((ClubEvent) e).getClubName());
            activityType.setText(((ClubEvent) e).getActivityType());
        }
    }

    private void save() {
        Event draft = existing != null ? existing.copy()
                : ctx.getEventService().newDraft((EventType) typeBox.getSelectedItem());
        draft.setTitle(title.getText());
        draft.setCategory((String) category.getSelectedItem());
        draft.setDescription(description.getText());
        draft.setDate(UIStyle.spinnerValue(date).toLocalDate());
        LocalTime s = UIStyle.spinnerValue(start).toLocalTime();
        LocalTime en = UIStyle.spinnerValue(end).toLocalTime();
        draft.setStartTime(s);
        draft.setEndTime(en);
        draft.setVenue(venue.getText());
        draft.setCapacity((Integer) capacity.getValue());
        draft.setRegistrationDeadline(UIStyle.spinnerValue(deadline));
        if (draft instanceof Workshop) {
            ((Workshop) draft).setInstructor(instructor.getText());
            ((Workshop) draft).setDuration(duration.getText());
        } else if (draft instanceof Conference) {
            ((Conference) draft).setSpeaker(speaker.getText());
            ((Conference) draft).setConferenceType(conferenceType.getText());
        } else if (draft instanceof ClubEvent) {
            ((ClubEvent) draft).setClubName(clubName.getText());
            ((ClubEvent) draft).setActivityType(activityType.getText());
        }
        final Event toSave = draft;
        String success;
        if (existing != null) {
            success = "Changes saved.";
        } else if (actor.canApproveEvents()) {
            success = "Event published.";
        } else {
            success = "Event submitted. It will appear to students once an administrator approves it.";
        }
        if (UIStyle.attempt(this, () -> {
            if (existing == null) {
                ctx.getEventService().createEvent(actor, toSave);
            } else {
                ctx.getEventService().updateEvent(actor, toSave);
            }
        }, success)) {
            saved = true;
            dispose();
        }
    }

    public boolean isSaved() {
        return saved;
    }
}
