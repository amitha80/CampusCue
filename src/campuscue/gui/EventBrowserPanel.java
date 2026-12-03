package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.model.Event;
import campuscue.model.EventCategories;
import campuscue.model.EventType;
import campuscue.model.SearchCriteria;
import campuscue.model.Student;
import campuscue.model.User;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/**
 * "Explore events" (UC02, F03, F06): search bar, category/type/club/date
 * filters and a sortable table with live countdowns (F11). Students get
 * Save/Register buttons; organisers and admins see the same public catalogue.
 * (Blueprint name: EventPanel.)
 */
public class EventBrowserPanel extends JPanel implements Refreshable, BaseDashboard.Disposable {

    private static final String ANY = "Any";
    private static final String[] DATE_OPTIONS = {"Any time", "Today", "Next 7 days", "This month", "Next 30 days"};

    private final AppContext ctx;
    private final User viewer;
    private final JTextField keyword = new JTextField(16);
    private final JComboBox<String> category = new JComboBox<>();
    private final JComboBox<Object> type = new JComboBox<>();
    private final JComboBox<String> organiser = new JComboBox<>();
    private final JComboBox<String> dates = new JComboBox<>(DATE_OPTIONS);
    private final EventTableModel model;
    private final JTable table;
    private final JLabel resultCount = UIStyle.muted("");
    private final Timer ticker;
    private boolean loadingFilters;

    public EventBrowserPanel(AppContext ctx, User viewer) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.viewer = viewer;
        model = new EventTableModel(ctx, EventTableModel.Column.TITLE, EventTableModel.Column.TYPE,
                EventTableModel.Column.CATEGORY, EventTableModel.Column.DATE, EventTableModel.Column.TIME,
                EventTableModel.Column.VENUE, EventTableModel.Column.ORGANISER, EventTableModel.Column.SEATS,
                EventTableModel.Column.STARTS_IN);
        table = new JTable(model);
        UIStyle.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(240);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    openDetails();
                }
            }
        });

        category.addItem(ANY);
        for (String c : EventCategories.ALL) {
            category.addItem(c);
        }
        type.addItem(ANY);
        for (EventType t : EventType.values()) {
            type.addItem(t);
        }

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filters.setBackground(UIStyle.SURFACE);
        filters.setBorder(UIStyle.cardBorder());
        filters.add(new JLabel("Search"));
        filters.add(keyword);
        filters.add(new JLabel("Category"));
        filters.add(category);
        filters.add(new JLabel("Type"));
        filters.add(type);
        filters.add(new JLabel("Club"));
        organiser.setPreferredSize(new Dimension(170, organiser.getPreferredSize().height));
        filters.add(organiser);
        filters.add(new JLabel("When"));
        filters.add(dates);
        JButton clear = UIStyle.secondaryButton("Clear");
        clear.addActionListener(e -> clearFilters());
        filters.add(clear);

        keyword.addActionListener(e -> search());
        keyword.getDocument().addDocumentListener(new SimpleDocumentListener(this::search));
        category.addActionListener(e -> search());
        type.addActionListener(e -> search());
        organiser.addActionListener(e -> search());
        dates.addActionListener(e -> search());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton details = UIStyle.secondaryButton("View details");
        details.addActionListener(e -> openDetails());
        JButton export = UIStyle.secondaryButton("Export list (.csv)");
        export.addActionListener(e -> ExportHelper.exportCsv(this, ctx, model.getEvents(), "campuscue_events"));
        actions.add(export);
        actions.add(details);
        if (viewer instanceof Student) {
            JButton save = UIStyle.secondaryButton("Save");
            save.addActionListener(e -> withSelected(ev -> UIStyle.attempt(this,
                    () -> ctx.getBookmarkService().addBookmark(viewer, ev.getEventId()), "Saved \"" + ev.getTitle() + "\".")));
            JButton register = UIStyle.primaryButton("Register");
            register.addActionListener(e -> withSelected(ev -> {
                if (StudentActions.register(this, ctx, viewer, ev)) {
                    search();
                }
            }));
            actions.add(save);
            actions.add(register);
        }

        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.add(filters, BorderLayout.NORTH);
        body.add(UIStyle.scroll(table), BorderLayout.CENTER);
        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.add(resultCount, BorderLayout.WEST);
        actions.setOpaque(false);
        south.add(actions, BorderLayout.EAST);
        body.add(south, BorderLayout.SOUTH);

        add(UIStyle.page("Explore events", "Approved, upcoming university events. Double-click a row for details.",
                null, body), BorderLayout.CENTER);

        ticker = new Timer(1000, e -> model.tick());
        ticker.start();
    }

    @Override
    public void refresh() {
        loadingFilters = true;
        Object selected = organiser.getSelectedItem();
        organiser.removeAllItems();
        organiser.addItem(ANY);
        for (String name : ctx.getEventService().getOrganiserNames()) {
            organiser.addItem(name);
        }
        organiser.setSelectedItem(selected == null ? ANY : selected);
        loadingFilters = false;
        search();
    }

    private void clearFilters() {
        loadingFilters = true;
        keyword.setText("");
        category.setSelectedIndex(0);
        type.setSelectedIndex(0);
        organiser.setSelectedIndex(0);
        dates.setSelectedIndex(0);
        loadingFilters = false;
        search();
    }

    private void search() {
        if (loadingFilters) {
            return;
        }
        SearchCriteria c = new SearchCriteria().keyword(keyword.getText());
        if (!ANY.equals(category.getSelectedItem())) {
            c.category((String) category.getSelectedItem());
        }
        if (type.getSelectedItem() instanceof EventType) {
            c.eventType((EventType) type.getSelectedItem());
        }
        if (organiser.getSelectedItem() != null && !ANY.equals(organiser.getSelectedItem())) {
            c.organiser((String) organiser.getSelectedItem());
        }
        LocalDate today = LocalDateTime.now(ctx.getClock()).toLocalDate();
        switch (dates.getSelectedIndex()) {
            case 1:
                c.dateRange(today, today);
                break;
            case 2:
                c.dateRange(today, today.plusDays(7));
                break;
            case 3:
                c.dateRange(today, today.with(TemporalAdjusters.lastDayOfMonth()));
                break;
            case 4:
                c.dateRange(today, today.plusDays(30));
                break;
            default:
                break;
        }
        List<Event> results = ctx.getEventService().searchEvents(c);
        model.setEvents(results);
        resultCount.setText(results.size() + " event" + (results.size() == 1 ? "" : "s") + " found");
    }

    private void withSelected(java.util.function.Consumer<Event> action) {
        int row = table.getSelectedRow();
        if (row < 0) {
            UIStyle.showInfo(this, "Select an event first.");
            return;
        }
        action.accept(model.getEventAt(table.convertRowIndexToModel(row)));
        search();
    }

    private void openDetails() {
        withSelected(ev -> new EventDetailsDialog(SwingUtilities.getWindowAncestor(this), ctx, viewer, ev)
                .setVisible(true));
    }

    @Override
    public void dispose() {
        ticker.stop();
    }
}
