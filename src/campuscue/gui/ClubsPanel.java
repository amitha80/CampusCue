package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.model.Club;
import campuscue.model.Event;
import campuscue.model.User;
import campuscue.util.AppInfo;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** Directory of the university's clubs and associations, with each club's upcoming events. */
public class ClubsPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final User viewer;
    private final ClubModel clubModel = new ClubModel();
    private final JTable clubTable = new JTable(clubModel);
    private final EventTableModel eventModel;
    private final JTable eventTable;
    private final JLabel about = new JLabel(" ");

    public ClubsPanel(AppContext ctx, User viewer) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.viewer = viewer;
        UIStyle.styleTable(clubTable);
        clubTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        clubTable.getColumnModel().getColumn(0).setPreferredWidth(380);
        clubTable.getColumnModel().getColumn(1).setPreferredWidth(220);
        clubTable.getColumnModel().getColumn(2).setPreferredWidth(110);
        clubTable.getColumnModel().getColumn(2).setMaxWidth(140);
        clubTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelectedClub();
            }
        });

        eventModel = new EventTableModel(ctx, EventTableModel.Column.TITLE, EventTableModel.Column.CATEGORY,
                EventTableModel.Column.DATE, EventTableModel.Column.TIME, EventTableModel.Column.VENUE,
                EventTableModel.Column.SEATS);
        eventTable = new JTable(eventModel);
        UIStyle.styleTable(eventTable);
        eventTable.getColumnModel().getColumn(0).setPreferredWidth(260);
        eventTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = eventTable.getSelectedRow();
                if (e.getClickCount() == 2 && row >= 0) {
                    Event ev = eventModel.getEventAt(eventTable.convertRowIndexToModel(row));
                    new EventDetailsDialog(SwingUtilities.getWindowAncestor(ClubsPanel.this), ctx, viewer, ev)
                            .setVisible(true);
                    showSelectedClub();
                }
            }
        });

        about.setFont(UIStyle.BODY);
        about.setForeground(UIStyle.TEXT);
        about.setBorder(BorderFactory.createEmptyBorder(10, 4, 8, 4));
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(about, BorderLayout.NORTH);
        bottom.add(UIStyle.scroll(eventTable), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, UIStyle.scroll(clubTable), bottom);
        split.setResizeWeight(0.55);
        split.setBorder(null);
        split.setOpaque(false);
        add(UIStyle.page("Clubs", "Every club and association at " + AppInfo.UNIVERSITY
                + ". Select one to see what it has coming up; double-click an event for details.", null, split),
                BorderLayout.CENTER);
    }

    private void showSelectedClub() {
        int row = clubTable.getSelectedRow();
        if (row < 0) {
            about.setText(" ");
            eventModel.setEvents(new ArrayList<>());
            return;
        }
        Club c = clubModel.rows.get(clubTable.convertRowIndexToModel(row));
        about.setText("<html><b>" + escape(c.getName()) + "</b> – " + escape(c.getDescription()) + "</html>");
        eventModel.setEvents(ctx.getClubService().getUpcomingEvents(c.getClubId()));
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    @Override
    public void refresh() {
        int selected = clubTable.getSelectedRow();
        List<Club> clubs = ctx.getClubService().getClubs();
        List<Integer> counts = new ArrayList<>();
        for (Club c : clubs) {
            counts.add(ctx.getClubService().getUpcomingEvents(c.getClubId()).size());
        }
        clubModel.set(clubs, counts);
        if (selected >= 0 && selected < clubs.size()) {
            clubTable.setRowSelectionInterval(selected, selected);
        } else if (!clubs.isEmpty()) {
            clubTable.setRowSelectionInterval(0, 0);
        }
    }

    private static class ClubModel extends AbstractTableModel {
        private final String[] cols = {"Club", "Type", "Upcoming"};
        private List<Club> rows = new ArrayList<>();
        private List<Integer> counts = new ArrayList<>();

        void set(List<Club> rows, List<Integer> counts) {
            this.rows = rows;
            this.counts = counts;
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return cols.length;
        }

        @Override
        public String getColumnName(int c) {
            return cols[c];
        }

        @Override
        public Object getValueAt(int r, int c) {
            Club club = rows.get(r);
            switch (c) {
                case 0:
                    return club.getName();
                case 1:
                    return club.getGroup().getDisplayName();
                default:
                    int n = counts.get(r);
                    return n == 0 ? "–" : n + (n == 1 ? " event" : " events");
            }
        }
    }
}
