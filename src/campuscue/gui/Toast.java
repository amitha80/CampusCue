package campuscue.gui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Small non-blocking pop-up in the bottom-right corner for reminders (EDT only). */
public final class Toast {

    private Toast() {
    }

    public static void show(Window owner, String title, String message) {
        if (owner == null || !owner.isShowing()) {
            return;
        }
        JWindow w = new JWindow(owner);
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setBackground(UIStyle.SIDEBAR);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 5, 0, 0, UIStyle.ACCENT),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        JLabel t = new JLabel(title);
        t.setFont(UIStyle.BODY_BOLD);
        t.setForeground(Color.WHITE);
        JLabel m = new JLabel("<html><body style='width:260px'>" + escape(message) + "</body></html>");
        m.setFont(UIStyle.SMALL);
        m.setForeground(UIStyle.SIDEBAR_TEXT);
        p.add(t, BorderLayout.NORTH);
        p.add(m, BorderLayout.CENTER);
        w.setContentPane(p);
        w.pack();
        Dimension size = w.getSize();
        Point loc = owner.getLocationOnScreen();
        w.setLocation(loc.x + owner.getWidth() - size.width - 24, loc.y + owner.getHeight() - size.height - 24);
        w.setAlwaysOnTop(true);
        w.setVisible(true);
        Timer timer = new Timer(7000, e -> w.dispose());
        timer.setRepeats(false);
        timer.start();
        p.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                timer.stop();
                w.dispose();
            }
        });
    }

    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
