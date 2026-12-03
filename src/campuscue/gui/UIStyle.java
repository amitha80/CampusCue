package campuscue.gui;

import campuscue.exceptions.CampusCueException;
import campuscue.exceptions.DataAccessException;
import campuscue.model.EventStatus;
import campuscue.util.DateTimeUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Shared colours, fonts, component factories and dialog helpers, so every
 * dashboard looks and behaves the same (blueprint 9.1).
 */
public final class UIStyle {

    private static final Logger LOG = Logger.getLogger(UIStyle.class.getName());

    public static final Color PRIMARY = new Color(0x3F51B5);
    public static final Color PRIMARY_DARK = new Color(0x283593);
    public static final Color ACCENT = new Color(0xFF7043);
    public static final Color BACKGROUND = new Color(0xF4F5FA);
    public static final Color SURFACE = Color.WHITE;
    public static final Color SIDEBAR = new Color(0x1F2340);
    public static final Color SIDEBAR_HOVER = new Color(0x2E335A);
    public static final Color TEXT = new Color(0x1F2333);
    public static final Color MUTED = new Color(0x6B7089);
    public static final Color BORDER = new Color(0xDDE0EC);
    public static final Color SUCCESS = new Color(0x2E7D32);
    public static final Color WARNING = new Color(0xB26A00);
    public static final Color DANGER = new Color(0xC62828);
    public static final Color INFO_BG = new Color(0xE8EAF6);
    public static final Color WARNING_BG = new Color(0xFFF3E0);

    public static final String FONT_FAMILY = pickFont();
    public static final Font BODY = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font BODY_BOLD = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font SMALL = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font H1 = new Font(FONT_FAMILY, Font.BOLD, 22);
    public static final Font H2 = new Font(FONT_FAMILY, Font.BOLD, 16);
    public static final Font STAT = new Font(FONT_FAMILY, Font.BOLD, 26);

    private UIStyle() {
    }

    private static String pickFont() {
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String preferred : new String[]{"Segoe UI", "Helvetica Neue", "Arial"}) {
            if (Arrays.asList(available).contains(preferred)) {
                return preferred;
            }
        }
        return Font.SANS_SERIF;
    }

    // ------------------------------------------------------------ components

    public static JButton primaryButton(String text) {
        return flatButton(text, PRIMARY, Color.WHITE);
    }

    public static JButton secondaryButton(String text) {
        JButton b = flatButton(text, SURFACE, PRIMARY);
        b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(6, 14, 6, 14)));
        return b;
    }

    public static JButton dangerButton(String text) {
        return flatButton(text, DANGER, Color.WHITE);
    }

    public static JButton flatButton(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setFont(BODY_BOLD);
        b.setBackground(bg);
        b.setForeground(fg);
        // BasicButtonUI paints the background of an opaque button, giving the same flat look on every OS
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        b.setOpaque(true);
        b.setFocusPainted(false);
        b.setBorderPainted(true);
        b.setBorder(BorderFactory.createEmptyBorder(7, 15, 7, 15));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        final Color normal = bg;
        b.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (b.isEnabled()) {
                    b.setBackground(normal.equals(SURFACE) ? INFO_BG : normal.darker());
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                b.setBackground(normal);
            }
        });
        return b;
    }

    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(H1);
        l.setForeground(TEXT);
        return l;
    }

    public static JLabel heading(String text) {
        JLabel l = new JLabel(text);
        l.setFont(H2);
        l.setForeground(TEXT);
        return l;
    }

    public static JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setFont(SMALL);
        l.setForeground(MUTED);
        return l;
    }

    /** White rounded-looking card with padding. */
    public static JPanel card() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBackground(SURFACE);
        p.setBorder(cardBorder());
        return p;
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(14, 16, 14, 16));
    }

    /** A page with a title row and the given body; used by every section. */
    public static JPanel page(String titleText, String subtitle, JComponent actions, JComponent body) {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setBackground(BACKGROUND);
        page.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JPanel titles = new JPanel(new BorderLayout(0, 2));
        titles.setOpaque(false);
        titles.add(title(titleText), BorderLayout.NORTH);
        if (subtitle != null) {
            titles.add(muted(subtitle), BorderLayout.SOUTH);
        }
        header.add(titles, BorderLayout.WEST);
        if (actions != null) {
            actions.setOpaque(false);
            header.add(actions, BorderLayout.EAST);
        }
        page.add(header, BorderLayout.NORTH);
        page.add(body, BorderLayout.CENTER);
        return page;
    }

    public static JScrollPane scroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createLineBorder(BORDER));
        sp.getViewport().setBackground(SURFACE);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    public static void styleTable(JTable table) {
        table.setFont(BODY);
        table.setRowHeight(28);
        table.setShowVerticalLines(false);
        table.setGridColor(BORDER);
        table.setSelectionBackground(INFO_BG);
        table.setSelectionForeground(TEXT);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setReorderingAllowed(false);
        JTableHeader header = table.getTableHeader();
        header.setFont(BODY_BOLD);
        header.setBackground(new Color(0xEEF0F7));
        header.setForeground(TEXT);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 30));
        DefaultTableCellRenderer statusRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean sel, boolean focus,
                                                           int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, value, sel, focus, row, col);
                l.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                l.setForeground(statusColor(String.valueOf(value)));
                l.setFont(BODY_BOLD);
                return l;
            }
        };
        table.setDefaultRenderer(EventStatus.class, statusRenderer);
        DefaultTableCellRenderer padded = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean sel, boolean focus,
                                                           int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, value, sel, focus, row, col);
                l.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return l;
            }
        };
        table.setDefaultRenderer(Object.class, padded);
        table.setDefaultRenderer(String.class, padded);
        DefaultTableCellRenderer number = new DefaultTableCellRenderer();
        number.setHorizontalAlignment(SwingConstants.CENTER);
        table.setDefaultRenderer(Integer.class, number);
    }

    public static Color statusColor(String status) {
        switch (status) {
            case "APPROVED":
            case "REGISTERED":
            case "ACTIVE":
                return SUCCESS;
            case "PENDING":
                return WARNING;
            case "REJECTED":
            case "CANCELLED":
                return DANGER;
            default:
                return TEXT;
        }
    }

    // --------------------------------------------------------- date spinners

    public static JSpinner dateSpinner(LocalDateTime initial) {
        return spinner(initial, "yyyy-MM-dd", Calendar.DAY_OF_MONTH);
    }

    public static JSpinner timeSpinner(LocalDateTime initial) {
        return spinner(initial, "HH:mm", Calendar.MINUTE);
    }

    public static JSpinner dateTimeSpinner(LocalDateTime initial) {
        return spinner(initial, "yyyy-MM-dd HH:mm", Calendar.MINUTE);
    }

    private static JSpinner spinner(LocalDateTime initial, String pattern, int field) {
        SpinnerDateModel model = new SpinnerDateModel(DateTimeUtil.toDate(initial), null, null, field);
        JSpinner s = new JSpinner(model);
        s.setEditor(new JSpinner.DateEditor(s, pattern));
        s.setFont(BODY);
        return s;
    }

    public static LocalDateTime spinnerValue(JSpinner s) {
        return DateTimeUtil.toLocalDateTime((Date) s.getValue());
    }

    // --------------------------------------------------------------- dialogs

    public static void showError(Component parent, Throwable e) {
        String title = e instanceof DataAccessException ? "Could not save" : "Unable to continue";
        String message = e instanceof CampusCueException ? e.getMessage()
                : "Unexpected error: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " – " + e.getMessage());
        if (!(e instanceof CampusCueException)) {
            LOG.log(Level.SEVERE, "Unexpected error", e);
        }
        JOptionPane.showMessageDialog(parent, message, title,
                e instanceof DataAccessException ? JOptionPane.ERROR_MESSAGE : JOptionPane.WARNING_MESSAGE);
    }

    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "CampusCue", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Please confirm",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** An action that may fail with a business or persistence error. */
    @FunctionalInterface
    public interface Action {
        void run() throws Exception;
    }

    /**
     * Runs a service call and shows the success message only if it completed;
     * any exception is shown instead (no false success – T16).
     *
     * @return true on success
     */
    public static boolean attempt(Component parent, Action action, String successMessage) {
        try {
            action.run();
            if (successMessage != null) {
                showInfo(parent, successMessage);
            }
            return true;
        } catch (Exception e) {
            showError(parent, e);
            return false;
        }
    }
}
